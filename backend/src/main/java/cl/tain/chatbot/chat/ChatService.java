package cl.tain.chatbot.chat;

import java.util.UUID;

import org.springframework.stereotype.Service;

import cl.tain.chatbot.auth.UsuarioAutenticado;
import cl.tain.chatbot.nlp.AnalisisMensaje;
import cl.tain.chatbot.nlp.Intencion;
import cl.tain.chatbot.nlp.NlpService;

/**
 * Orquesta la conversación: recupera el estado del cliente, analiza su mensaje (PLN)
 * y decide si responde una consulta o avanza en el proceso de venta.
 */
@Service
public class ChatService {

    private final ConversacionStore store;
    private final NlpService nlp;
    private final RespuestaInformativa informativa;
    private final FlujoVenta flujo;

    public ChatService(ConversacionStore store, NlpService nlp, RespuestaInformativa informativa, FlujoVenta flujo) {
        this.store = store;
        this.nlp = nlp;
        this.informativa = informativa;
        this.flujo = flujo;
    }

    /** Mensaje de un cliente anónimo. */
    public ChatResponse responder(ChatRequest request) {
        return responder(request, null);
    }

    /**
     * @param usuario cliente identificado por su token, o null si no ha iniciado sesión
     */
    public ChatResponse responder(ChatRequest request, UsuarioAutenticado usuario) {
        String sessionId = request.sessionId() == null || request.sessionId().isBlank()
            ? UUID.randomUUID().toString() : request.sessionId();
        Conversacion conversacion = store.obtenerOCrear(sessionId);
        protegerConversacion(conversacion, usuario);
        AnalisisMensaje analisis = nlp.analizar(request.mensaje());

        // Después de firmar, la conversación sigue como al inicio (se puede contratar otro producto)
        boolean libre = conversacion.getEstado() == EstadoConversacion.INICIO
            || conversacion.getEstado() == EstadoConversacion.FINALIZADO;
        ChatResponse respuesta = libre
            ? enInicio(conversacion, analisis)
            : flujo.continuar(conversacion, analisis, usuario)
                .orElseGet(() -> interrupcion(conversacion, analisis));

        return respuesta.toBuilder().sessionId(sessionId).estado(conversacion.getEstado()).build();
    }

    /**
     * Una conversación en la que ya se identificó un cliente solo puede continuarla ese mismo cliente.
     * Si el token falta (cerró sesión o expiró) o es de otra persona, se vuelve a pedir el inicio de sesión
     * antes de mostrar o pedir datos personales.
     */
    private void protegerConversacion(Conversacion c, UsuarioAutenticado usuario) {
        if (c.getUsuarioId() == null || (usuario != null && usuario.id().equals(c.getUsuarioId()))) {
            return;
        }
        c.setUsuarioId(null);
        if (c.getEstado().compareTo(EstadoConversacion.DATOS_PERSONALES) >= 0
            && c.getEstado() != EstadoConversacion.FINALIZADO) {
            c.setEstado(EstadoConversacion.AUTENTICACION);
        }
    }

    private ChatResponse enInicio(Conversacion c, AnalisisMensaje a) {
        boolean simular = a.tiene(Intencion.SIMULAR);
        boolean contratar = a.tiene(Intencion.CONTRATAR) && !a.tiene(Intencion.INFO_PRODUCTO);
        // "¿Es seguro contratar por este chat?" es una pregunta, no una solicitud de contratación
        if (contratar && !simular && a.esPregunta()) {
            var info = informativa.intentar(a);
            if (info.isPresent()) {
                return info.get();
            }
        }
        if (simular || contratar) {
            return a.producto() != null ? flujo.iniciar(c, a.producto(), a) : flujo.pedirProducto(c, simular);
        }
        return informativa.responder(a);
    }

    /**
     * El cliente hizo otra pregunta en medio de la venta: se responde y se le recuerda
     * lo que estaba pendiente, sin perder el avance.
     */
    private ChatResponse interrupcion(Conversacion c, AnalisisMensaje a) {
        ChatResponse paso = flujo.pasoActual(c);
        return informativa.intentar(a)
            .map(info -> paso.toBuilder()
                .respuesta(info.respuesta() + "\n\nContinuemos: " + paso.respuesta())
                .build())
            .orElseGet(() -> paso.toBuilder()
                .respuesta("No entendí tu respuesta. " + paso.respuesta())
                .build());
    }
}

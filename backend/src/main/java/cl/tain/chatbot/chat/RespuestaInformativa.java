package cl.tain.chatbot.chat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;

import cl.tain.chatbot.faq.FaqMatch;
import cl.tain.chatbot.faq.FaqService;
import cl.tain.chatbot.nlp.AnalisisMensaje;
import cl.tain.chatbot.nlp.Intencion;
import cl.tain.chatbot.producto.Producto;
import cl.tain.chatbot.producto.ProductoDto;
import cl.tain.chatbot.producto.ProductoService;
import cl.tain.chatbot.producto.TipoProducto;

/** Respuestas que no cambian el paso de la conversación: saludos, catálogo, FAQ e información de productos. */
@Component
public class RespuestaInformativa {

    static final List<String> OPCIONES_INICIO = List.of(
        "Ver productos", "Simular un crédito", "Requisitos del crédito", "Hablar con un ejecutivo");

    private final FaqService faqService;
    private final ProductoService productoService;

    public RespuestaInformativa(FaqService faqService, ProductoService productoService) {
        this.faqService = faqService;
        this.productoService = productoService;
    }

    /** Respuesta informativa; si no entiende el mensaje, pide reformularlo. */
    public ChatResponse responder(AnalisisMensaje a) {
        return intentar(a).orElseGet(() -> ChatResponse.texto(
            "Disculpa, no entendí tu pregunta. Puedes preguntarme por nuestros productos, "
                + "requisitos, tasas o costos. También puedes elegir una opción:",
            OPCIONES_INICIO));
    }

    /** Respuesta informativa, o vacío si el mensaje no corresponde a nada conocido. */
    public Optional<ChatResponse> intentar(AnalisisMensaje a) {
        Producto producto = a.producto();

        // Si se menciona un producto, se quitan sus palabras para que la FAQ se elija
        // por lo que se pregunta (tasa, requisitos, costo...) y no por el nombre del producto.
        Set<String> tokensFaq = new HashSet<>(a.tokens());
        if (producto != null) {
            tokensFaq.removeAll(productoService.palabrasIdentificadoras(producto));
        }
        Optional<FaqMatch> faq = faqService.buscarMejor(tokensFaq, producto);
        // Una coincidencia débil (solo palabras sueltas del texto de la pregunta, sin palabras clave)
        // no debe tapar una intención clara como "Necesito ayuda" o "Hola"
        boolean faqDebil = faq.isEmpty() || faq.get().puntaje() < 1;
        boolean nadaConcreto = faqDebil && producto == null;

        if (a.tiene(Intencion.SALUDO) && nadaConcreto) {
            return Optional.of(ChatResponse.texto(
                "¡Hola! Soy el asistente virtual de Banco TAIN. Puedo contarte sobre nuestros productos, "
                    + "simular un crédito y ayudarte a contratarlo. ¿En qué te ayudo?",
                OPCIONES_INICIO));
        }
        if (a.tiene(Intencion.DESPEDIDA) && nadaConcreto) {
            return Optional.of(ChatResponse.texto("¡Gracias por conversar conmigo! Que tengas un buen día.",
                List.of("Ver productos")));
        }
        if (a.tiene(Intencion.AYUDA) && nadaConcreto) {
            return Optional.of(ChatResponse.texto(
                "Puedo responder preguntas sobre nuestros productos, simular créditos e inversiones y "
                    + "guiarte para contratar. Escribe tu consulta o elige una opción:",
                OPCIONES_INICIO));
        }
        if (a.tiene(Intencion.VER_PRODUCTOS) && producto == null) {
            return Optional.of(catalogo());
        }
        if (faq.isPresent() && !a.tiene(Intencion.INFO_PRODUCTO)) {
            return Optional.of(respuestaFaq(faq.get()));
        }
        if (producto != null) {
            return Optional.of(detalleProducto(producto));
        }
        return faq.map(this::respuestaFaq);
    }

    public ChatResponse catalogo() {
        List<ProductoDto> productos = productoService.listar().stream().map(ProductoDto::from).toList();
        return ChatResponse.builder()
            .respuesta("Estos son nuestros productos. Elige uno para ver más detalles o contratarlo:")
            .opciones(productos.stream().map(p -> "Información sobre " + p.nombre()).toList())
            .productos(productos)
            .build();
    }

    private ChatResponse respuestaFaq(FaqMatch match) {
        Producto p = match.faq().getProducto();
        if (p == null) {
            return ChatResponse.texto(match.faq().getRespuesta(), OPCIONES_INICIO);
        }
        return ChatResponse.builder()
            .respuesta(match.faq().getRespuesta())
            .opciones(opcionesProducto(p))
            .productos(List.of(ProductoDto.from(p)))
            .build();
    }

    private ChatResponse detalleProducto(Producto p) {
        StringBuilder texto = new StringBuilder(p.getNombre()).append(": ").append(p.getDescripcion());
        if (p.getBeneficios() != null) {
            texto.append("\n\nBeneficios: ").append(p.getBeneficios());
        }
        if (p.getRequisitos() != null) {
            texto.append("\n\nRequisitos: ").append(p.getRequisitos());
        }
        return ChatResponse.builder()
            .respuesta(texto.toString())
            .opciones(opcionesProducto(p))
            .productos(List.of(ProductoDto.from(p)))
            .build();
    }

    private static List<String> opcionesProducto(Producto p) {
        List<String> opciones = new ArrayList<>();
        opciones.add("Contratar " + p.getNombre());
        if (p.getTipo() == TipoProducto.CREDITO || p.getTipo() == TipoProducto.INVERSION) {
            opciones.add("Simular " + p.getNombre());
        }
        opciones.add("Ver productos");
        return opciones;
    }
}

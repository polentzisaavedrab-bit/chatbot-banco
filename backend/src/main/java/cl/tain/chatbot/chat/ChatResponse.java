package cl.tain.chatbot.chat;

import java.util.List;

import cl.tain.chatbot.producto.ProductoDto;
import lombok.Builder;

/**
 * Respuesta del chatbot.
 *
 * @param sessionId identificador de la conversación
 * @param respuesta texto que se muestra al cliente
 * @param opciones  respuestas rápidas sugeridas (botones)
 * @param productos productos para mostrar como tarjetas
 * @param resumen   resumen de la solicitud (simulación), o null
 * @param estado    paso actual de la conversación
 * @param accion    acción especial que debe mostrar el frontend (por ejemplo "LOGIN"), o null
 * @param folioContrato folio del contrato a firmar o ya firmado, o null
 */
@Builder(toBuilder = true)
public record ChatResponse(
    String sessionId,
    String respuesta,
    List<String> opciones,
    List<ProductoDto> productos,
    ResumenVenta resumen,
    EstadoConversacion estado,
    String accion,
    String folioContrato) {

    public ChatResponse {
        opciones = opciones == null ? List.of() : opciones;
        productos = productos == null ? List.of() : productos;
    }

    public static ChatResponse texto(String respuesta, List<String> opciones) {
        return ChatResponse.builder().respuesta(respuesta).opciones(opciones).build();
    }
}

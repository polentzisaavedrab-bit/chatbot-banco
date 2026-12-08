package cl.tain.chatbot.faq;

/** Pregunta frecuente enviada al frontend. */
public record FaqDto(Long id, String pregunta, String respuesta, String codigoProducto) {

    public static FaqDto from(Faq f) {
        return new FaqDto(f.getId(), f.getPregunta(), f.getRespuesta(),
            f.getProducto() == null ? null : f.getProducto().getCodigo());
    }
}

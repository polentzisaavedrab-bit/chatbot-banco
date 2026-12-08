package cl.tain.chatbot.faq;

/** Resultado de buscar una pregunta frecuente: la FAQ encontrada y su puntaje de coincidencia. */
public record FaqMatch(Faq faq, double puntaje) {
}

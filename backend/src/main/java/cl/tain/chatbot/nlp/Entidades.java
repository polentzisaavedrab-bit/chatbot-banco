package cl.tain.chatbot.nlp;

/**
 * Datos numéricos encontrados en un mensaje.
 *
 * @param monto        monto en pesos, cuando es claro que es dinero ("2 millones", "$500.000")
 * @param plazoMeses   plazo en meses ("24 meses", "2 años")
 * @param numeroSuelto número sin unidad ("24"); se interpreta según la pregunta pendiente
 */
public record Entidades(Long monto, Integer plazoMeses, Long numeroSuelto) {

    public boolean vacio() {
        return monto == null && plazoMeses == null && numeroSuelto == null;
    }
}

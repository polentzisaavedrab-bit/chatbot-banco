package cl.tain.chatbot.producto;

import java.math.BigDecimal;

/** Resultado de simular un crédito. Los montos están en pesos chilenos. */
public record SimulacionDto(
    String codigoProducto,
    long monto,
    int plazoMeses,
    BigDecimal tasaAnual,
    BigDecimal tasaMensual,
    long cuotaMensual,
    long totalAPagar,
    long interesesTotales) {
}

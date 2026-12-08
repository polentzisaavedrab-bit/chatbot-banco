package cl.tain.chatbot.producto;

import java.math.BigDecimal;

/** Resultado de simular una inversión (depósito a plazo). Montos en pesos chilenos. */
public record InversionDto(
    String codigoProducto,
    long monto,
    int plazoMeses,
    BigDecimal tasaAnual,
    long ganancia,
    long totalAlVencimiento) {
}

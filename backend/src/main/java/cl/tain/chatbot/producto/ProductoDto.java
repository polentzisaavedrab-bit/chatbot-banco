package cl.tain.chatbot.producto;

import java.math.BigDecimal;

/** Datos de un producto que se envían al frontend. */
public record ProductoDto(
    String codigo,
    String nombre,
    TipoProducto tipo,
    String descripcion,
    BigDecimal tasaAnual,
    Long montoMinimo,
    Long montoMaximo,
    Integer plazoMinimoMeses,
    Integer plazoMaximoMeses,
    Long costoMantencion,
    String requisitos,
    String beneficios) {

    public static ProductoDto from(Producto p) {
        return new ProductoDto(p.getCodigo(), p.getNombre(), p.getTipo(), p.getDescripcion(),
            p.getTasaAnual(), p.getMontoMinimo(), p.getMontoMaximo(), p.getPlazoMinimoMeses(),
            p.getPlazoMaximoMeses(), p.getCostoMantencion(), p.getRequisitos(), p.getBeneficios());
    }
}

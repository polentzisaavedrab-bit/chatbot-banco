package cl.tain.chatbot.chat;

import java.time.Instant;

import lombok.Getter;
import lombok.Setter;

/** Estado de la conversación de un cliente: en qué paso va y qué datos ha entregado. */
@Getter
@Setter
public class Conversacion {

    private final String id;
    private EstadoConversacion estado = EstadoConversacion.INICIO;
    private String codigoProducto;
    private Long monto;
    private Integer plazoMeses;
    /** Usuario que inició sesión en esta conversación (null si aún no se identifica). */
    private Long usuarioId;
    private Instant ultimaActividad = Instant.now();
    /** Momento en que se pidió el formulario de datos; sirve para saber si el cliente ya lo envió. */
    private Instant datosSolicitadosEn;
    /** Contrato generado para esta venta (pendiente de firma o firmado). */
    private String folioContrato;

    public Conversacion(String id) {
        this.id = id;
    }

    /** Olvida la venta en curso y vuelve al inicio. */
    public void reiniciarVenta() {
        estado = EstadoConversacion.INICIO;
        codigoProducto = null;
        monto = null;
        plazoMeses = null;
        datosSolicitadosEn = null;
        folioContrato = null;
    }
}

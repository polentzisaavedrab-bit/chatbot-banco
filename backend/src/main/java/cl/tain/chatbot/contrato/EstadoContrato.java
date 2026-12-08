package cl.tain.chatbot.contrato;

public enum EstadoContrato {
    /** Generado a partir del resumen; el cliente aún no lo firma. */
    PENDIENTE_FIRMA,
    /** Firmado por el cliente y sellado con la firma digital del banco. */
    FIRMADO,
    /** El cliente canceló la contratación antes de firmar. */
    ANULADO
}

package cl.tain.chatbot.chat;

/**
 * Pasos de la conversación (máquina de estados del proceso de venta).
 *
 * <pre>
 * INICIO ──contratar──▶ SELECCION_PRODUCTO ──producto──▶ SIMULACION ──datos completos──▶ CONFIRMACION
 *    ▲                                                        ▲                              │ sí
 *    └──────────────── cancelar (desde cualquier paso) ───────┴──── cambiar ◀────────────────┤
 *                                                                                            ▼
 *                         FINALIZADO ◀── FIRMA ◀── RESUMEN_CONTRATO ◀── DATOS_PERSONALES ◀── AUTENTICACION
 * </pre>
 */
public enum EstadoConversacion {
    /** Conversación libre: saludos, preguntas frecuentes, información de productos. */
    INICIO,
    /** El cliente quiere contratar pero no ha dicho qué producto. */
    SELECCION_PRODUCTO,
    /** Se piden monto y plazo para simular. */
    SIMULACION,
    /** Se muestra el resumen y se pide confirmación. */
    CONFIRMACION,
    /** Se requiere iniciar sesión antes de pedir datos personales. */
    AUTENTICACION,
    /** Se piden los datos personales del cliente. */
    DATOS_PERSONALES,
    /** Se muestra el contrato para revisión. */
    RESUMEN_CONTRATO,
    /** El cliente firma el contrato. */
    FIRMA,
    /** Venta terminada. */
    FINALIZADO
}

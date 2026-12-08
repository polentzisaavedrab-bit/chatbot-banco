package cl.tain.chatbot.nlp;

/** Lo que el cliente quiere hacer con su mensaje. Un mensaje puede tener varias intenciones. */
public enum Intencion {
    SALUDO,
    DESPEDIDA,
    AYUDA,
    VER_PRODUCTOS,
    INFO_PRODUCTO,
    CONTRATAR,
    SIMULAR,
    CONFIRMAR,
    NEGAR,
    CAMBIAR,
    CANCELAR
}

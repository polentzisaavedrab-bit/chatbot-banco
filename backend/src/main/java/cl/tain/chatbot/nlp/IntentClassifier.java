package cl.tain.chatbot.nlp;

import java.util.Set;

/**
 * Clasificador de intenciones.
 * La implementación actual usa reglas y palabras clave ({@link ReglasIntentClassifier}),
 * pero podría reemplazarse por una API externa de PLN (por ejemplo un modelo de lenguaje)
 * implementando esta misma interfaz, sin cambiar el resto del chatbot.
 */
public interface IntentClassifier {

    /**
     * @param mensaje          texto del cliente
     * @param mencionaProducto si el mensaje nombra algún producto
     * @return intenciones detectadas (vacío si no se reconoce ninguna)
     */
    Set<Intencion> clasificar(String mensaje, boolean mencionaProducto);
}

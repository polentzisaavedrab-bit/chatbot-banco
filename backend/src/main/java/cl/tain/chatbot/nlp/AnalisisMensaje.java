package cl.tain.chatbot.nlp;

import java.util.Set;

import cl.tain.chatbot.producto.Producto;

/**
 * Resultado de analizar un mensaje del cliente.
 *
 * @param texto       mensaje original
 * @param tokens      palabras relevantes (sin stopwords)
 * @param intenciones intenciones detectadas
 * @param producto    producto mencionado, o null
 * @param entidades   montos y plazos encontrados
 * @param esPregunta  si el mensaje parece una pregunta
 */
public record AnalisisMensaje(
    String texto,
    Set<String> tokens,
    Set<Intencion> intenciones,
    Producto producto,
    Entidades entidades,
    boolean esPregunta) {

    public boolean tiene(Intencion intencion) {
        return intenciones.contains(intencion);
    }
}

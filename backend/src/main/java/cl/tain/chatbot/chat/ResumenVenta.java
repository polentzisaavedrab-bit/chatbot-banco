package cl.tain.chatbot.chat;

import java.util.List;

/** Resumen de la solicitud que se muestra al cliente como tabla (por ejemplo, la simulación del crédito). */
public record ResumenVenta(String titulo, List<Linea> lineas) {

    public record Linea(String etiqueta, String valor) {
    }
}

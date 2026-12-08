package cl.tain.chatbot.chat;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Guarda en memoria las conversaciones activas, identificadas por sessionId.
 * Una conversación sin actividad por 30 minutos se descarta y comienza de nuevo.
 */
@Component
public class ConversacionStore {

    static final Duration EXPIRACION = Duration.ofMinutes(30);
    private static final int MAXIMO_ANTES_DE_LIMPIAR = 1000;

    private final Map<String, Conversacion> conversaciones = new ConcurrentHashMap<>();

    public Conversacion obtenerOCrear(String sessionId) {
        Instant ahora = Instant.now();
        Conversacion c = conversaciones.compute(sessionId,
            (id, actual) -> actual == null || expirada(actual, ahora) ? new Conversacion(id) : actual);
        c.setUltimaActividad(ahora);
        if (conversaciones.size() > MAXIMO_ANTES_DE_LIMPIAR) {
            conversaciones.values().removeIf(conv -> expirada(conv, ahora));
        }
        return c;
    }

    private static boolean expirada(Conversacion c, Instant ahora) {
        return c.getUltimaActividad().plus(EXPIRACION).isBefore(ahora);
    }
}

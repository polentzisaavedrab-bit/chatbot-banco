package cl.tain.chatbot.nlp;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

/**
 * Preprocesamiento básico de lenguaje natural en español:
 * minúsculas, quitar tildes y signos, separar en palabras (tokens),
 * eliminar palabras vacías (stopwords), reducir plurales simples
 * y tolerar errores de tipeo con la distancia de edición.
 */
@Component
public class TextNormalizer {

    private static final Set<String> STOPWORDS = Set.of(
        "a", "al", "algo", "algun", "alguna", "ante", "con", "de", "del", "el", "ella", "en", "entre",
        "es", "esta", "este", "esto", "ha", "hay", "la", "las", "le", "lo", "los", "me", "mi", "mis",
        "muy", "o", "para", "pero", "por", "que", "se", "si", "sin", "sobre", "su", "sus", "te", "tu",
        "tus", "un", "una", "uno", "unos", "unas", "y", "ya", "yo", "favor", "porfa", "porfavor",
        "cual", "cuales", "son", "ser", "puedo", "puede", "tiene", "tienen", "tengo", "como");

    /** Minúsculas, sin tildes ni signos de puntuación, espacios simples. */
    public String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return sinTildes(texto).replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
    }

    /** Minúsculas y sin tildes, conservando números y signos. */
    public String sinTildes(String texto) {
        return Normalizer.normalize(texto.toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    /** Todas las palabras del texto (incluidas las vacías como "si" o "no"), en singular aproximado. */
    public Set<String> palabras(String texto) {
        String normalizado = normalizar(texto);
        if (normalizado.isEmpty()) {
            return Set.of();
        }
        return Arrays.stream(normalizado.split(" "))
            .map(this::singular)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** Palabras relevantes del texto, sin stopwords y en forma singular aproximada. */
    public Set<String> tokens(String texto) {
        String normalizado = normalizar(texto);
        if (normalizado.isEmpty()) {
            return Set.of();
        }
        return Arrays.stream(normalizado.split(" "))
            .filter(t -> !STOPWORDS.contains(t))
            .map(this::singular)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** Convierte una lista "a,b,c" (palabras clave) en tokens normalizados. */
    public Set<String> tokensDeLista(String listaSeparadaPorComas) {
        if (listaSeparadaPorComas == null || listaSeparadaPorComas.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(listaSeparadaPorComas.split(","))
            .map(this::normalizar)
            .filter(t -> !t.isEmpty())
            .map(this::singular)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** Reducción muy simple de plurales: "creditos" -> "credito". */
    String singular(String palabra) {
        if (palabra.length() > 4 && palabra.endsWith("s")) {
            return palabra.substring(0, palabra.length() - 1);
        }
        return palabra;
    }

    /** ¿El conjunto contiene la palabra, exacta o con un error de tipeo? */
    public boolean contieneSimilar(Set<String> conjunto, String palabra) {
        if (conjunto.contains(palabra)) {
            return true;
        }
        return conjunto.stream().anyMatch(c -> esSimilar(c, palabra));
    }

    /**
     * Dos palabras son similares si son iguales o difieren en pocas letras.
     * Solo se aplica a palabras largas para evitar confusiones como "cuenta" / "cuesta".
     * Se permite 1 error desde 7 letras y 2 errores desde 10 letras.
     */
    public boolean esSimilar(String a, String b) {
        if (a.equals(b)) {
            return true;
        }
        int largo = Math.min(a.length(), b.length());
        if (largo < 7 || Math.abs(a.length() - b.length()) > 2) {
            return false;
        }
        int permitido = largo >= 10 ? 2 : 1;
        return distancia(a, b) <= permitido;
    }

    /** Distancia de edición (Damerau-Levenshtein restringida): inserciones, borrados, cambios y trasposiciones. */
    static int distancia(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) d[i][0] = i;
        for (int j = 0; j <= b.length(); j++) d[0][j] = j;
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int costo = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + costo);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + 1);
                }
            }
        }
        return d[a.length()][b.length()];
    }
}

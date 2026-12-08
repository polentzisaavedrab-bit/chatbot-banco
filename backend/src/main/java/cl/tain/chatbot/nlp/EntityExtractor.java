package cl.tain.chatbot.nlp;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

/**
 * Extrae montos y plazos escritos de distintas formas:
 * "$1.500.000", "1500000", "2 millones", "2,5 millones", "500 mil", "medio millón",
 * "24 meses", "dos años", "un año".
 */
@Component
public class EntityExtractor {

    private static final Map<String, String> NUMEROS_EN_PALABRAS = Map.ofEntries(
        Map.entry("un", "1"), Map.entry("una", "1"), Map.entry("uno", "1"), Map.entry("dos", "2"),
        Map.entry("tres", "3"), Map.entry("cuatro", "4"), Map.entry("cinco", "5"), Map.entry("seis", "6"),
        Map.entry("siete", "7"), Map.entry("ocho", "8"), Map.entry("nueve", "9"), Map.entry("diez", "10"),
        Map.entry("once", "11"), Map.entry("doce", "12"), Map.entry("quince", "15"), Map.entry("dieciocho", "18"),
        Map.entry("veinte", "20"), Map.entry("veinticuatro", "24"), Map.entry("treinta", "30"),
        Map.entry("cuarenta", "40"), Map.entry("cincuenta", "50"), Map.entry("sesenta", "60"),
        Map.entry("cien", "100"), Map.entry("quinientos", "500"), Map.entry("medio", "0.5"));

    private static final Pattern NUMERO_EN_PALABRAS = Pattern.compile(
        "\\b(" + String.join("|", NUMEROS_EN_PALABRAS.keySet()) + ")\\s+(?=(millones|millon|mil|meses|mes|anos|ano)\\b)");

    private static final Pattern PLAZO = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(anos|ano|meses|mes)\\b");

    private static final Pattern MONTO = Pattern.compile(
        "(\\$)?\\s*(\\d{1,3}(?:\\.\\d{3})+|\\d+(?:[.,]\\d+)?)\\s*(millones|millon|mill|mm|lucas|luca|mil|k)?\\b");

    private final TextNormalizer normalizer;

    public EntityExtractor(TextNormalizer normalizer) {
        this.normalizer = normalizer;
    }

    public Entidades extraer(String mensaje) {
        if (mensaje == null || mensaje.isBlank()) {
            return new Entidades(null, null, null);
        }
        String texto = reemplazarNumerosEnPalabras(normalizer.sinTildes(mensaje));

        Integer plazo = null;
        Matcher mp = PLAZO.matcher(texto);
        if (mp.find()) {
            double n = Double.parseDouble(mp.group(1).replace(',', '.'));
            plazo = (int) Math.round(mp.group(2).startsWith("ano") ? n * 12 : n);
            texto = texto.substring(0, mp.start()) + " " + texto.substring(mp.end());
        }

        Long monto = null;
        Long suelto = null;
        Matcher mm = MONTO.matcher(texto);
        while (mm.find()) {
            boolean conSigno = mm.group(1) != null;
            String multiplicador = mm.group(3);
            double valor = numero(mm.group(2)) * factor(multiplicador);
            long redondeado = Math.round(valor);
            if (monto == null && (conSigno || multiplicador != null || redondeado >= 1000)) {
                monto = redondeado;
            } else if (suelto == null && multiplicador == null && !conSigno) {
                suelto = redondeado;
            }
        }
        return new Entidades(monto, plazo, suelto);
    }

    private String reemplazarNumerosEnPalabras(String texto) {
        Matcher m = NUMERO_EN_PALABRAS.matcher(texto);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(sb, NUMEROS_EN_PALABRAS.get(m.group(1)) + " ");
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** "1.500.000" -> 1500000 ; "2,5" -> 2.5 ; "2.5" -> 2.5 */
    private static double numero(String texto) {
        if (texto.matches("\\d{1,3}(\\.\\d{3})+")) {
            return Double.parseDouble(texto.replace(".", ""));
        }
        return Double.parseDouble(texto.replace(',', '.'));
    }

    private static double factor(String multiplicador) {
        if (multiplicador == null) return 1;
        return switch (multiplicador) {
            case "millones", "millon", "mill", "mm" -> 1_000_000;
            default -> 1_000; // mil, luca(s), k
        };
    }
}

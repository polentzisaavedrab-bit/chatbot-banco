package cl.tain.chatbot.common;

/**
 * Utilidades para el RUT chileno.
 * El dígito verificador se calcula con el algoritmo módulo 11:
 * se multiplican los dígitos de derecha a izquierda por 2, 3, 4, 5, 6, 7, 2, 3...,
 * se suman, y el verificador es 11 - (suma % 11) (11 -> "0", 10 -> "K").
 */
public final class Rut {

    private Rut() {
    }

    /** "12.345.678-5" o "123456785" -> "12345678-5". Devuelve null si el formato no es válido. */
    public static String normalizar(String rut) {
        if (rut == null) {
            return null;
        }
        String limpio = rut.replaceAll("[.\\s-]", "").toUpperCase();
        if (!limpio.matches("\\d{7,8}[0-9K]")) {
            return null;
        }
        return limpio.substring(0, limpio.length() - 1) + "-" + limpio.charAt(limpio.length() - 1);
    }

    /** "12345678-5" -> "12.345.678-5" (para mostrar). */
    public static String formatear(String rut) {
        String normalizado = normalizar(rut);
        if (normalizado == null) {
            return rut;
        }
        String[] partes = normalizado.split("-");
        String numero = String.format(java.util.Locale.ROOT, "%,d", Long.parseLong(partes[0])).replace(',', '.');
        return numero + "-" + partes[1];
    }

    /** ¿El RUT tiene formato correcto y dígito verificador válido? */
    public static boolean esValido(String rut) {
        String normalizado = normalizar(rut);
        if (normalizado == null) {
            return false;
        }
        String[] partes = normalizado.split("-");
        return calcularDigito(partes[0]) == partes[1].charAt(0);
    }

    public static char calcularDigito(String numero) {
        int suma = 0;
        int factor = 2;
        for (int i = numero.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(numero.charAt(i)) * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int resto = 11 - (suma % 11);
        return resto == 11 ? '0' : resto == 10 ? 'K' : Character.forDigit(resto, 10);
    }
}

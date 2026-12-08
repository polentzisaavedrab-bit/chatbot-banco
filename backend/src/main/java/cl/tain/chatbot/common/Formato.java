package cl.tain.chatbot.common;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

/** Utilidades para mostrar valores al cliente. */
public final class Formato {

    private Formato() {
    }

    /** 1500000 -> "$1.500.000" */
    public static String pesos(long valor) {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols();
        simbolos.setGroupingSeparator('.');
        return "$" + new DecimalFormat("#,##0", simbolos).format(valor);
    }

    /** 18.50 -> "18,5%" */
    public static String porcentaje(BigDecimal valor) {
        return valor.stripTrailingZeros().toPlainString().replace('.', ',') + "%";
    }
}

package cl.tain.chatbot.cliente;

import jakarta.persistence.Converter;

/** Cifra columnas numéricas (por ejemplo, el ingreso mensual). */
@Converter
public class NumeroCifradoConverter extends ConversorCifrado<Long> {

    public NumeroCifradoConverter(CifradoService cifrado) {
        super(cifrado);
    }

    @Override
    protected String aTexto(Long valor) {
        return valor.toString();
    }

    @Override
    protected Long desdeTexto(String texto) {
        return Long.valueOf(texto);
    }
}

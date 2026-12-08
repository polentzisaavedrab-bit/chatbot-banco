package cl.tain.chatbot.cliente;

import jakarta.persistence.Converter;

/** Cifra columnas de texto. */
@Converter
public class TextoCifradoConverter extends ConversorCifrado<String> {

    public TextoCifradoConverter(CifradoService cifrado) {
        super(cifrado);
    }

    @Override
    protected String aTexto(String valor) {
        return valor;
    }

    @Override
    protected String desdeTexto(String texto) {
        return texto;
    }
}

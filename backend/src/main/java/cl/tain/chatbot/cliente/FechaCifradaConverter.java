package cl.tain.chatbot.cliente;

import java.time.LocalDate;

import jakarta.persistence.Converter;

/** Cifra columnas de fecha (por ejemplo, la fecha de nacimiento). */
@Converter
public class FechaCifradaConverter extends ConversorCifrado<LocalDate> {

    public FechaCifradaConverter(CifradoService cifrado) {
        super(cifrado);
    }

    @Override
    protected String aTexto(LocalDate valor) {
        return valor.toString();
    }

    @Override
    protected LocalDate desdeTexto(String texto) {
        return LocalDate.parse(texto);
    }
}

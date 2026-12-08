package cl.tain.chatbot.cliente;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Cifra columnas binarias (por ejemplo, el PDF firmado de un contrato). */
@Converter
public class BytesCifradosConverter implements AttributeConverter<byte[], String> {

    private final CifradoService cifrado;

    public BytesCifradosConverter(CifradoService cifrado) {
        this.cifrado = cifrado;
    }

    @Override
    public String convertToDatabaseColumn(byte[] datos) {
        return datos == null ? null : cifrado.cifrarBytes(datos);
    }

    @Override
    public byte[] convertToEntityAttribute(String columna) {
        return columna == null ? null : cifrado.descifrarBytes(columna);
    }
}

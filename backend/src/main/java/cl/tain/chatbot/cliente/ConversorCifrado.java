package cl.tain.chatbot.cliente;

import jakarta.persistence.AttributeConverter;

/**
 * Base de los conversores JPA que cifran una columna al guardarla y la descifran al leerla.
 * Hibernate los crea a través de Spring, por lo que reciben el {@link CifradoService} inyectado.
 *
 * @param <T> tipo del atributo en la entidad
 */
public abstract class ConversorCifrado<T> implements AttributeConverter<T, String> {

    private final CifradoService cifrado;

    protected ConversorCifrado(CifradoService cifrado) {
        this.cifrado = cifrado;
    }

    protected abstract String aTexto(T valor);

    protected abstract T desdeTexto(String texto);

    @Override
    public String convertToDatabaseColumn(T valor) {
        return valor == null ? null : cifrado.cifrar(aTexto(valor));
    }

    @Override
    public T convertToEntityAttribute(String columna) {
        return columna == null ? null : desdeTexto(cifrado.descifrar(columna));
    }
}

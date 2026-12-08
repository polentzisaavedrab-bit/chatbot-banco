package cl.tain.chatbot.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RutTest {

    @ParameterizedTest(name = "{0} válido={1}")
    @CsvSource({
        "11.111.111-1, true",
        "12.345.678-5, true",
        "123456785, true",
        "7.775.735-k, true",
        "12.345.678-9, false",
        "1234, false",
        "abc, false",
    })
    void validaDigitoVerificador(String rut, boolean esperado) {
        assertThat(Rut.esValido(rut)).isEqualTo(esperado);
    }

    @ParameterizedTest
    @CsvSource({"12.345.678-5, 12345678-5", "7775735k, 7775735-K"})
    void normaliza(String entrada, String esperado) {
        assertThat(Rut.normalizar(entrada)).isEqualTo(esperado);
    }

    @Test
    void formateaConPuntos() {
        assertThat(Rut.formatear("11111111-1")).isEqualTo("11.111.111-1");
        assertThat(Rut.formatear("9876543k")).isEqualTo("9.876.543-K");
    }
}

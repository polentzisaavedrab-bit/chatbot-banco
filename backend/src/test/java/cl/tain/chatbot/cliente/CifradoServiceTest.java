package cl.tain.chatbot.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;

import org.junit.jupiter.api.Test;

class CifradoServiceTest {

    private static final String CLAVE = "1yp6uTo/v3v2obn9kgeigAscg8VD9SvQBQ5cyD6U4KQ=";
    private final CifradoService cifrado = new CifradoService(CLAVE);

    @Test
    void cifraYDescifra() {
        String c = cifrado.cifrar("Av. Siempre Viva 742, Ñuñoa");
        assertThat(c).startsWith("v1:").doesNotContain("Siempre");
        assertThat(cifrado.descifrar(c)).isEqualTo("Av. Siempre Viva 742, Ñuñoa");
    }

    @Test
    void mismoTextoDaResultadosDistintos() {
        // IV aleatorio: no se puede saber si dos clientes tienen el mismo dato comparando columnas
        assertThat(cifrado.cifrar("+56 9 1234 5678")).isNotEqualTo(cifrado.cifrar("+56 9 1234 5678"));
    }

    @Test
    void detectaDatosAlterados() {
        byte[] bytes = Base64.getDecoder().decode(cifrado.cifrar("800000").substring(3));
        bytes[bytes.length - 1] ^= 1;
        String alterado = "v1:" + Base64.getEncoder().encodeToString(bytes);
        assertThatThrownBy(() -> cifrado.descifrar(alterado)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void otraClaveNoPuedeDescifrar() {
        String otraClave = Base64.getEncoder().encodeToString(new byte[32]);
        String c = cifrado.cifrar("secreto");
        assertThatThrownBy(() -> new CifradoService(otraClave).descifrar(c)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rechazaClavesDeLargoIncorrecto() {
        assertThatThrownBy(() -> new CifradoService(Base64.getEncoder().encodeToString(new byte[16])))
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void normalizaTelefono() {
        assertThat(ClienteService.normalizarTelefono("+56912345678")).isEqualTo("+56 9 1234 5678");
        assertThat(ClienteService.normalizarTelefono("9 1234-5678")).isEqualTo("+56 9 1234 5678");
    }
}

package cl.tain.chatbot.contrato;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class FirmaDigitalServiceTest {

    private final FirmaDigitalService banco = new FirmaDigitalService("", "");
    private final byte[] documento = "Contrato de prueba".getBytes(StandardCharsets.UTF_8);

    @Test
    void firmaValidaParaElMismoDocumento() {
        String firma = banco.firmar(documento);
        assertThat(banco.verificar(documento, firma)).isTrue();
    }

    @Test
    void cualquierCambioInvalidaLaFirma() {
        String firma = banco.firmar(documento);
        byte[] alterado = "Contrato de prueba.".getBytes(StandardCharsets.UTF_8);
        assertThat(banco.verificar(alterado, firma)).isFalse();
    }

    @Test
    void otraClaveNoValidaLaFirma() {
        String firma = new FirmaDigitalService("", "").firmar(documento);
        assertThat(banco.verificar(documento, firma)).isFalse();
        assertThat(banco.verificar(documento, "no-es-base64!")).isFalse();
    }

    @Test
    void hashSha256() {
        assertThat(FirmaDigitalService.sha256("abc".getBytes(StandardCharsets.UTF_8)))
            .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void clavePublicaEnPem() {
        assertThat(banco.clavePublicaPem()).startsWith("-----BEGIN PUBLIC KEY-----").contains("-----END PUBLIC KEY-----");
    }

    @Test
    void abreviaNombre() {
        assertThat(ContratoService.abreviar("Ana María Pérez Soto")).isEqualTo("Ana M. P. S.");
    }

    private static String pem(String tipo, byte[] clave) {
        return "-----BEGIN " + tipo + "-----\n" + Base64.getMimeEncoder().encodeToString(clave) + "\n-----END " + tipo + "-----";
    }

    @Test
    void cargaClavesDesdePem() throws Exception {
        KeyPairGenerator generador = KeyPairGenerator.getInstance("RSA");
        generador.initialize(2048);
        KeyPair par = generador.generateKeyPair();
        FirmaDigitalService configurado = new FirmaDigitalService(
            pem("PRIVATE KEY", par.getPrivate().getEncoded()), pem("PUBLIC KEY", par.getPublic().getEncoded()));

        String firma = configurado.firmar(documento);
        assertThat(configurado.verificar(documento, firma)).isTrue();
        // La misma clave, cargada otra vez, verifica la firma (sobrevive a reinicios)
        FirmaDigitalService reiniciado = new FirmaDigitalService(
            pem("PRIVATE KEY", par.getPrivate().getEncoded()), pem("PUBLIC KEY", par.getPublic().getEncoded()));
        assertThat(reiniciado.verificar(documento, firma)).isTrue();
        assertThat(reiniciado.clavePublicaPem().replaceAll("\\s", ""))
            .isEqualTo(pem("PUBLIC KEY", par.getPublic().getEncoded()).replaceAll("\\s", ""));
    }

    @Test
    void clavesMalFormadasImpidenIniciar() {
        assertThatThrownBy(() -> new FirmaDigitalService("-----BEGIN PRIVATE KEY-----AAAA-----END PRIVATE KEY-----",
            "-----BEGIN PUBLIC KEY-----AAAA-----END PUBLIC KEY-----")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void enProduccionSinClavesNoInicia() {
        assertThatThrownBy(() -> new FirmaDigitalService("", "", true))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("FIRMA_CLAVE_PRIVADA");
    }
}

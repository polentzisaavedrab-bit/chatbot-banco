package cl.tain.chatbot.contrato;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HexFormat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Firma digital del banco sobre los contratos (RSA 2048 + SHA-256).
 * <p>
 * Al firmar un contrato se calcula el hash SHA-256 del PDF y se firma con la clave privada del banco.
 * Cualquiera puede verificar con la clave pública que el PDF no fue modificado y que lo emitió el banco.
 * <p>
 * Las claves se leen de {@code app.firma.clave-privada} y {@code app.firma.clave-publica} (PEM, PKCS#8 y X.509).
 * Si no están definidas se genera un par nuevo al iniciar (solo para desarrollo: al reiniciar cambian).
 */
@Service
public class FirmaDigitalService {

    private static final Logger log = LoggerFactory.getLogger(FirmaDigitalService.class);
    static final String ALGORITMO_FIRMA = "SHA256withRSA";

    private final PrivateKey clavePrivada;
    private final PublicKey clavePublica;

    public FirmaDigitalService(String privadaPem, String publicaPem) {
        this(privadaPem, publicaPem, false);
    }

    /**
     * @param requeridas si es true (producción) y faltan las claves, la aplicación no inicia:
     *                   con claves temporales los contratos dejarían de verificarse al reiniciar
     */
    @Autowired
    public FirmaDigitalService(@Value("${app.firma.clave-privada:}") String privadaPem,
                               @Value("${app.firma.clave-publica:}") String publicaPem,
                               @Value("${app.firma.requeridas:false}") boolean requeridas) {
        if (requeridas && (privadaPem.isBlank() || publicaPem.isBlank())) {
            throw new IllegalStateException(
                "Faltan las claves de firma: defina FIRMA_CLAVE_PRIVADA y FIRMA_CLAVE_PUBLICA");
        }
        try {
            if (privadaPem.isBlank() || publicaPem.isBlank()) {
                KeyPairGenerator generador = KeyPairGenerator.getInstance("RSA");
                generador.initialize(2048);
                KeyPair par = generador.generateKeyPair();
                clavePrivada = par.getPrivate();
                clavePublica = par.getPublic();
                log.warn("No se configuraron claves RSA (app.firma.*): se generó un par temporal solo para desarrollo");
            } else {
                KeyFactory fabrica = KeyFactory.getInstance("RSA");
                clavePrivada = fabrica.generatePrivate(new PKCS8EncodedKeySpec(desdePem(privadaPem)));
                clavePublica = fabrica.generatePublic(new X509EncodedKeySpec(desdePem(publicaPem)));
            }
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudieron cargar las claves de firma", e);
        }
    }

    /** Firma el documento y devuelve la firma en Base64. */
    public String firmar(byte[] documento) {
        try {
            Signature firma = Signature.getInstance(ALGORITMO_FIRMA);
            firma.initSign(clavePrivada);
            firma.update(documento);
            return Base64.getEncoder().encodeToString(firma.sign());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo firmar el documento", e);
        }
    }

    /** ¿La firma corresponde a este documento exacto y a la clave del banco? */
    public boolean verificar(byte[] documento, String firmaBase64) {
        try {
            Signature firma = Signature.getInstance(ALGORITMO_FIRMA);
            firma.initVerify(clavePublica);
            firma.update(documento);
            return firma.verify(Base64.getDecoder().decode(firmaBase64));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    public static String sha256(byte[] documento) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(documento));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Clave pública en formato PEM, para que terceros puedan verificar las firmas. */
    public String clavePublicaPem() {
        String base64 = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(clavePublica.getEncoded());
        return "-----BEGIN PUBLIC KEY-----\n" + base64 + "\n-----END PUBLIC KEY-----\n";
    }

    private static byte[] desdePem(String pem) {
        String base64 = pem.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
        return Base64.getDecoder().decode(base64);
    }
}

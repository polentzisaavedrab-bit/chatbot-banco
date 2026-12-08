package cl.tain.chatbot.cliente;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Cifrado simétrico AES-256-GCM para datos personales guardados en la base de datos.
 * <p>
 * Cada valor se cifra con un vector de inicialización (IV) aleatorio de 12 bytes, por lo que
 * el mismo texto produce un resultado distinto cada vez. GCM además autentica el contenido:
 * si alguien modifica el valor en la base de datos, el descifrado falla.
 * <p>
 * Formato guardado: {@code v1:<Base64(IV || texto cifrado || etiqueta)>}.
 */
@Service
public class CifradoService {

    private static final String PREFIJO = "v1:";
    private static final String ALGORITMO = "AES/GCM/NoPadding";
    private static final int LARGO_IV = 12;
    private static final int LARGO_ETIQUETA_BITS = 128;

    private final SecretKey clave;
    private final SecureRandom random = new SecureRandom();

    public CifradoService(@Value("${app.cifrado.clave}") String claveBase64) {
        byte[] bytes = Base64.getDecoder().decode(claveBase64);
        if (bytes.length != 32) {
            throw new IllegalStateException("app.cifrado.clave debe ser una clave AES de 256 bits (32 bytes en Base64)");
        }
        this.clave = new SecretKeySpec(bytes, "AES");
    }

    public String cifrar(String texto) {
        return texto == null ? null : cifrarBytes(texto.getBytes(StandardCharsets.UTF_8));
    }

    public String descifrar(String valor) {
        return valor == null ? null : new String(descifrarBytes(valor), StandardCharsets.UTF_8);
    }

    /** Cifra contenido binario (por ejemplo, el PDF de un contrato) y lo devuelve como texto. */
    public String cifrarBytes(byte[] datos) {
        try {
            byte[] iv = new byte[LARGO_IV];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(ALGORITMO);
            cipher.init(Cipher.ENCRYPT_MODE, clave, new GCMParameterSpec(LARGO_ETIQUETA_BITS, iv));
            byte[] cifrado = cipher.doFinal(datos);
            byte[] salida = ByteBuffer.allocate(iv.length + cifrado.length).put(iv).put(cifrado).array();
            return PREFIJO + Base64.getEncoder().encodeToString(salida);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo cifrar el dato", e);
        }
    }

    public byte[] descifrarBytes(String valor) {
        if (!valor.startsWith(PREFIJO)) {
            throw new IllegalStateException("Dato cifrado con formato desconocido");
        }
        try {
            byte[] entrada = Base64.getDecoder().decode(valor.substring(PREFIJO.length()));
            Cipher cipher = Cipher.getInstance(ALGORITMO);
            cipher.init(Cipher.DECRYPT_MODE, clave, new GCMParameterSpec(LARGO_ETIQUETA_BITS, entrada, 0, LARGO_IV));
            return cipher.doFinal(entrada, LARGO_IV, entrada.length - LARGO_IV);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("No se pudo descifrar el dato (clave incorrecta o dato alterado)", e);
        }
    }
}

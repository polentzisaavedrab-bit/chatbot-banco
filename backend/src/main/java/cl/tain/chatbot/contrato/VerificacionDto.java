package cl.tain.chatbot.contrato;

import java.time.Instant;

/**
 * Resultado de verificar un PDF. No incluye datos personales completos: cualquiera puede verificar.
 *
 * @param titular nombre del titular con apellidos abreviados ("Ana P.")
 */
public record VerificacionDto(
    boolean valido,
    String mensaje,
    String folio,
    String producto,
    String titular,
    Instant firmadoEn,
    String hashSha256
) {

    static VerificacionDto invalido(String mensaje, String hash) {
        return new VerificacionDto(false, mensaje, null, null, null, null, hash);
    }
}

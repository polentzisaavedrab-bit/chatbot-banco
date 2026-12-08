package cl.tain.chatbot.contrato;

import java.time.Instant;

/** Información del contrato para su dueño. */
public record ContratoDto(
    String folio,
    String producto,
    EstadoContrato estado,
    Instant creadoEn,
    Instant firmadoEn,
    String hashSha256,
    String firmaBanco
) {

    static ContratoDto from(Contrato c) {
        return new ContratoDto(c.getFolio(), c.getProductoNombre(), c.getEstado(), c.getCreadoEn(),
            c.getFirmadoEn(), c.getHashSha256(), c.getFirmaBanco());
    }
}

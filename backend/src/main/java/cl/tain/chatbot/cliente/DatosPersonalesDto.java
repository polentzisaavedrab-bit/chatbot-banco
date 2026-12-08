package cl.tain.chatbot.cliente;

import java.time.Instant;
import java.time.LocalDate;

/** Datos del titular para el formulario y el contrato. Solo se entregan al propio cliente. */
public record DatosPersonalesDto(
    String rut,
    String nombre,
    String email,
    LocalDate fechaNacimiento,
    String telefono,
    String direccion,
    String comuna,
    String region,
    String ocupacion,
    Long ingresoMensual,
    Instant actualizadoEn
) {

    static DatosPersonalesDto from(Cliente c) {
        var u = c.getUsuario();
        return new DatosPersonalesDto(u.getRut(), u.getNombre(), u.getEmail(), c.getFechaNacimiento(),
            c.getTelefono(), c.getDireccion(), c.getComuna(), c.getRegion(), c.getOcupacion(),
            c.getIngresoMensual(), c.getActualizadoEn());
    }

    public String direccionCompleta() {
        return direccion + ", " + comuna + ", " + region;
    }
}

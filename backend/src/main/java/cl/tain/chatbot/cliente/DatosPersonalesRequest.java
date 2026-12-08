package cl.tain.chatbot.cliente;

import java.time.LocalDate;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos personales que el cliente completa en el formulario del chat. */
public record DatosPersonalesRequest(
    @NotNull(message = "Ingresa tu fecha de nacimiento.")
    @Past(message = "La fecha de nacimiento debe ser anterior a hoy.")
    LocalDate fechaNacimiento,

    @NotBlank(message = "Ingresa tu teléfono celular.")
    @Pattern(regexp = "^(\\+?56)?\\s*9[\\s-]*\\d{4}[\\s-]*\\d{4}$",
        message = "Ingresa un celular chileno válido, por ejemplo +56 9 1234 5678.")
    String telefono,

    @NotBlank(message = "Ingresa tu dirección.")
    @Size(max = 150, message = "La dirección puede tener hasta 150 caracteres.")
    String direccion,

    @NotBlank(message = "Ingresa tu comuna.")
    @Size(max = 60, message = "La comuna puede tener hasta 60 caracteres.")
    String comuna,

    @NotBlank(message = "Selecciona tu región.")
    @Size(max = 60, message = "La región puede tener hasta 60 caracteres.")
    String region,

    @NotBlank(message = "Ingresa tu ocupación.")
    @Size(max = 80, message = "La ocupación puede tener hasta 80 caracteres.")
    String ocupacion,

    @NotNull(message = "Ingresa tu ingreso mensual líquido.")
    @Min(value = 0, message = "El ingreso no puede ser negativo.")
    @Max(value = 1_000_000_000L, message = "Revisa el ingreso ingresado.")
    Long ingresoMensual,

    @AssertTrue(message = "Debes autorizar el tratamiento de tus datos personales para continuar.")
    boolean aceptaTratamientoDatos
) {
}

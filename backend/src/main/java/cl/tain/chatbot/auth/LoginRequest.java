package cl.tain.chatbot.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
    @NotBlank(message = "El RUT es obligatorio") @Size(max = 15) String rut,
    @NotBlank(message = "La contraseña es obligatoria") @Size(max = 72) String password) {
}

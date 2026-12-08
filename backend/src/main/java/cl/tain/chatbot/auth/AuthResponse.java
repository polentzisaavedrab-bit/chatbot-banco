package cl.tain.chatbot.auth;

import java.time.Instant;

/** Respuesta de un inicio de sesión exitoso: el token JWT y los datos del usuario. */
public record AuthResponse(String token, Instant expiraEn, UsuarioDto usuario) {
}

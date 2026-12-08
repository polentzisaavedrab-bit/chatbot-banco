package cl.tain.chatbot.auth;

/** Datos públicos del usuario (nunca incluye la contraseña). */
public record UsuarioDto(String rut, String nombre, String email) {

    public static UsuarioDto from(Usuario u) {
        return new UsuarioDto(u.getRut(), u.getNombre(), u.getEmail());
    }
}

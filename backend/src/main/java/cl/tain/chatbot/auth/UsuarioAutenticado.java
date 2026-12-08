package cl.tain.chatbot.auth;

/** Usuario identificado a partir de un token válido. Se usa como "principal" de Spring Security. */
public record UsuarioAutenticado(Long id, String rut, String nombre) {

    public String primerNombre() {
        return nombre.trim().split("\\s+")[0];
    }
}

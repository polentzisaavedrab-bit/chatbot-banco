package cl.tain.chatbot.cliente;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import cl.tain.chatbot.auth.UsuarioAutenticado;
import jakarta.validation.Valid;

/**
 * Datos personales del cliente autenticado. Siempre se usa el id del token ("me"),
 * nunca uno recibido en la URL, para que nadie pueda leer o modificar datos de otra persona.
 */
@RestController
@RequestMapping("/api/clientes/me/datos")
public class ClienteController {

    private final ClienteService service;

    public ClienteController(ClienteService service) {
        this.service = service;
    }

    @GetMapping
    public DatosPersonalesDto obtener(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return service.obtener(usuario.id())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aún no has registrado tus datos personales."));
    }

    @PutMapping
    public DatosPersonalesDto guardar(@AuthenticationPrincipal UsuarioAutenticado usuario,
                                      @Valid @RequestBody DatosPersonalesRequest request) {
        return service.guardar(usuario.id(), request);
    }
}

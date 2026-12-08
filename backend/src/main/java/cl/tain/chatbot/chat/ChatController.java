package cl.tain.chatbot.chat;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.tain.chatbot.auth.UsuarioAutenticado;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService service;

    public ChatController(ChatService service) {
        this.service = service;
    }

    @PostMapping
    public ChatResponse conversar(@Valid @RequestBody ChatRequest request,
                                  @AuthenticationPrincipal UsuarioAutenticado usuario) {
        // El chat es público; si viene un token válido, "usuario" identifica al cliente
        return service.responder(request, usuario);
    }
}

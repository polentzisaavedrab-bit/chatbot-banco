package cl.tain.chatbot.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Mensaje que envía el cliente al chatbot. */
public record ChatRequest(
    @Size(max = 64) String sessionId,
    @NotBlank @Size(max = 500) String mensaje) {
}

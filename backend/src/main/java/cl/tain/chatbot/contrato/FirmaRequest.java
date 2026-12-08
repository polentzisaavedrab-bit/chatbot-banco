package cl.tain.chatbot.contrato;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Firma del cliente.
 *
 * @param firmaImagen       trazo dibujado en el navegador, como "data:image/png;base64,..."
 * @param aceptaCondiciones el cliente declara haber leído y aceptado el contrato
 */
public record FirmaRequest(
    @NotBlank(message = "Dibuja tu firma.")
    @Size(max = 500_000, message = "La imagen de la firma es demasiado grande.")
    String firmaImagen,

    @AssertTrue(message = "Debes declarar que leíste y aceptas el contrato.")
    boolean aceptaCondiciones
) {
}

package cl.tain.chatbot.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Rutas del frontend (React Router). Al recargar la página en /verificar el servidor
 * debe devolver index.html para que React muestre la página correcta.
 */
@Controller
public class SpaController {

    @GetMapping("/verificar")
    public String verificar() {
        return "forward:/index.html";
    }
}

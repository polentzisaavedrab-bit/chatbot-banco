package cl.tain.chatbot.chat;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ChatControllerTest {

    @Autowired
    private MockMvc mvc;

    private ResultActions enviar(String mensaje) throws Exception {
        // Cada mensaje en una sesión nueva: estas pruebas no dependen del estado de la conversación
        String json = "{\"sessionId\":\"" + UUID.randomUUID() + "\",\"mensaje\":\"" + mensaje + "\"}";
        return mvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @ParameterizedTest(name = "\"{0}\" -> contiene \"{1}\"")
    @CsvSource(delimiter = '|', value = {
        "Hola                                   | asistente virtual",
        "¿Cuál es el horario de atención?       | 9:00 a 14:00",
        "Requisitos del crédito                 | 6 meses de antigüedad",
        "¿Qué tasa de interés tiene el crédito? | 18,5% anual",
        "¿Cuánto cuesta la tarjeta?             | 2.990",
        "¿La cuenta vista tiene costo?          | no tiene costo",
        "Quiero saber del Crédito de Consumo    | Beneficios",
        "Información sobre Depósito a Plazo     | Rentabilidad garantizada",
        "Hablar con un ejecutivo                | 600 000 0000",
        "¿Es seguro contratar por este chat?    | cifrados",
        "asdfgh qwerty                          | no entendí",
        "Muchas gracias, chao                   | Que tengas un buen día",
        "Necesito ayuda                         | Puedo responder preguntas",
        "¿Qué necesito para contratar?          | Necesitas tu RUT",
        "Contratar                              | ¿Qué producto te gustaría contratar?",
    })
    void respondeSegunLaPregunta(String mensaje, String esperado) throws Exception {
        enviar(mensaje)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.respuesta", containsString(esperado)));
    }

    @Test
    void verProductosDevuelveTarjetasYOpciones() throws Exception {
        enviar("Ver productos")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.productos", hasSize(4)))
            .andExpect(jsonPath("$.opciones", hasSize(4)));
    }

    @Test
    void mensajeVacioEsRechazado() throws Exception {
        enviar("").andExpect(status().isBadRequest());
    }

    @Test
    void endpointDeSimulacion() throws Exception {
        mvc.perform(get("/api/productos/credito-consumo/simulacion").param("monto", "2000000").param("plazo", "24"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.plazoMeses").value(24));
        mvc.perform(get("/api/productos/credito-consumo/simulacion").param("monto", "10").param("plazo", "24"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail", containsString("monto")));
    }
}

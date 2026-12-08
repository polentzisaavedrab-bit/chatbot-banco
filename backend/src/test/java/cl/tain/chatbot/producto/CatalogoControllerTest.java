package cl.tain.chatbot.producto;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

/** Catálogo público: productos, simulaciones y preguntas frecuentes. */
@SpringBootTest
@AutoConfigureMockMvc
class CatalogoControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ProductoService service;

    @Test
    void simulaUnDepositoAPlazo() throws Exception {
        mvc.perform(get("/api/productos/deposito-plazo/simulacion").param("monto", "1000000").param("plazo", "6"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ganancia").value(30000))
            .andExpect(jsonPath("$.totalAlVencimiento").value(1030000));
    }

    @Test
    void productoInexistenteDa404() throws Exception {
        mvc.perform(get("/api/productos/no-existe")).andExpect(status().isNotFound());
    }

    @Test
    void simulacionFueraDeRangoDa400() throws Exception {
        mvc.perform(get("/api/productos/credito-consumo/simulacion").param("monto", "100").param("plazo", "12"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("El monto debe estar entre $500.000 y $30.000.000."));
    }

    @Test
    void listaPreguntasFrecuentes() throws Exception {
        mvc.perform(get("/api/faqs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(greaterThan(10)))
            .andExpect(jsonPath("$[0].pregunta").isNotEmpty());
    }

    @Test
    void soloLasInversionesSeSimulanComoInversion() {
        assertThatThrownBy(() -> service.simularInversion("credito-consumo", 1_000_000, 12))
            .isInstanceOf(ResponseStatusException.class);
    }
}

package cl.tain.chatbot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;

import cl.tain.chatbot.cliente.ClientesDePrueba;

/**
 * Prueba de punta a punta: recorre toda la venta solo a través de la API HTTP, como lo hace el frontend.
 * Preguntar → simular → confirmar → crear cuenta → datos personales → contrato → firma → verificación.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RecorridoCompletoTest {

    @Autowired
    private MockMvc mvc;

    private final String sesion = UUID.randomUUID().toString();
    private String token;

    private DocumentContext llamar(AbstractMockHttpServletRequestBuilder<?> request, int estadoHttp) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        String cuerpo = mvc.perform(request)
            .andExpect(status().is(estadoHttp))
            .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        return JsonPath.parse(cuerpo.isEmpty() ? "{}" : cuerpo);
    }

    private static AbstractMockHttpServletRequestBuilder<?> json(AbstractMockHttpServletRequestBuilder<?> r, String cuerpo) {
        return r.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }

    private DocumentContext chat(String mensaje) throws Exception {
        return llamar(json(post("/api/chat"), """
            {"sessionId":"%s","mensaje":"%s"}""".formatted(sesion, mensaje)), 200);
    }

    private static String estado(DocumentContext r) {
        return r.read("$.estado");
    }

    @Test
    void ventaCompletaDeUnCredito() throws Exception {
        // 1. Preguntas frecuentes antes de decidir
        DocumentContext r = chat("¿Qué requisitos piden para el crédito?");
        assertThat(r.read("$.respuesta", String.class)).contains("antigüedad");

        // 2. Simulación en un solo mensaje y confirmación
        r = chat("Quiero un préstamo de 4 millones a 48 meses");
        assertThat(estado(r)).isEqualTo("CONFIRMACION");
        r = chat("Sí, continuar");
        assertThat(estado(r)).isEqualTo("AUTENTICACION");
        assertThat(r.read("$.accion", String.class)).isEqualTo("LOGIN");

        // 3. Crea una cuenta (el token identifica al cliente en adelante)
        String rut = ClientesDePrueba.rutAlAzar();
        r = llamar(json(post("/api/auth/registro"), """
            {"rut":"%s","nombre":"Camila Rojas","email":"%s@correo.cl","password":"Camila2026"}"""
            .formatted(rut, rut)), 201);
        token = r.read("$.token");

        r = chat("Ya inicié sesión");
        assertThat(estado(r)).isEqualTo("DATOS_PERSONALES");
        assertThat(r.read("$.respuesta", String.class)).startsWith("Gracias, Camila.");

        // 4. Datos personales (se guardan cifrados)
        llamar(json(put("/api/clientes/me/datos"), """
            {"fechaNacimiento":"1992-03-15","telefono":"+56 9 8765 4321","direccion":"Los Leones 456",
             "comuna":"Providencia","region":"Metropolitana de Santiago","ocupacion":"Contadora",
             "ingresoMensual":1800000,"aceptaTratamientoDatos":true}"""), 200);
        r = chat("Ya completé mis datos");
        assertThat(estado(r)).isEqualTo("RESUMEN_CONTRATO");
        assertThat(r.read("$.resumen.titulo", String.class)).isEqualTo("Contrato: Crédito de Consumo");

        // 5. Contrato: borrador, firma del cliente y sello del banco
        r = chat("Sí, firmar");
        assertThat(estado(r)).isEqualTo("FIRMA");
        String folio = r.read("$.folioContrato");

        byte[] borrador = mvc.perform(get("/api/contratos/" + folio + "/pdf").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(borrador, 0, 5)).isEqualTo("%PDF-");

        r = llamar(json(post("/api/contratos/" + folio + "/firma"), """
            {"firmaImagen":"%s","aceptaCondiciones":true}""".formatted(ClientesDePrueba.firmaPng(true))), 200);
        assertThat(r.read("$.estado", String.class)).isEqualTo("FIRMADO");

        r = chat("Ya firmé el contrato");
        assertThat(estado(r)).isEqualTo("FINALIZADO");
        assertThat(r.read("$.accion", String.class)).isEqualTo("CONTRATO_FIRMADO");

        // 6. Descarga del PDF firmado y verificación pública (sin token)
        byte[] firmado = mvc.perform(get("/api/contratos/" + folio + "/pdf").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        token = null;
        r = llamar(multipart("/api/contratos/verificar")
            .file(new MockMultipartFile("archivo", "contrato.pdf", "application/pdf", firmado)), 200);
        assertThat(r.read("$.valido", Boolean.class)).isTrue();
        assertThat(r.read("$.titular", String.class)).isEqualTo("Camila R.");
    }
}

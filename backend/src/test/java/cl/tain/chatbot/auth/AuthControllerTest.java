package cl.tain.chatbot.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UsuarioRepository repository;

    private ResultActions registrar(String rut, String email, String password) throws Exception {
        String json = """
            {"rut":"%s","nombre":"Ana Pérez","email":"%s","password":"%s"}""".formatted(rut, email, password);
        return mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions login(String rut, String password) throws Exception {
        String json = """
            {"rut":"%s","password":"%s"}""".formatted(rut, password);
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void registroCreaCuentaYGuardaHashBCrypt() throws Exception {
        registrar("12.345.678-5", "ana@correo.cl", "Segura123")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.usuario.rut").value("12345678-5"))
            .andExpect(jsonPath("$.usuario.password").doesNotExist());

        Usuario u = repository.findByRut("12345678-5").orElseThrow();
        assertThat(u.getPasswordHash()).startsWith("$2").isNotEqualTo("Segura123");

        registrar("12345678-5", "otro@correo.cl", "Segura123").andExpect(status().isConflict());
    }

    @Test
    void registroValidaDatos() throws Exception {
        registrar("12.345.678-9", "x@correo.cl", "Segura123")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errores.rut").value("El RUT no es válido"));
        registrar("9.876.543-3", "x@correo.cl", "corta")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errores.password").exists());
        registrar("9.876.543-3", "no-es-correo", "Segura123")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errores.email").exists());
    }

    @Test
    void loginConUsuarioDemo() throws Exception {
        login("11.111.111-1", "Demo1234")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.usuario.nombre").value("Cliente Demo"));
    }

    @Test
    void loginIncorrectoNoRevelaSiElRutExiste() throws Exception {
        login("11111111-1", "Equivocada1")
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.detail").value("RUT o contraseña incorrectos"));
        login("22222222-2", "Equivocada1")
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.detail").value("RUT o contraseña incorrectos"));
    }

    @Test
    void bloqueaLaCuentaTrasCincoIntentosFallidos() throws Exception {
        registrar("15.555.555-6", "bloqueo@correo.cl", "Correcta123").andExpect(status().isCreated());
        for (int i = 0; i < AuthService.MAX_INTENTOS; i++) {
            login("15555555-6", "Mala12345").andExpect(status().isUnauthorized());
        }
        // Ni siquiera la contraseña correcta funciona mientras está bloqueada
        login("15555555-6", "Correcta123").andExpect(status().isLocked());
    }

    @Test
    void meRequiereTokenValido() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer token-falso"))
            .andExpect(status().isUnauthorized());

        String respuesta = login("11111111-1", "Demo1234").andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(respuesta, "$.token");
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rut").value("11111111-1"));
    }

    @Test
    void tokenInvalidoNoBloqueaElChatPublico() throws Exception {
        mvc.perform(post("/api/chat").header("Authorization", "Bearer token-falso")
                .contentType(MediaType.APPLICATION_JSON).content("{\"mensaje\":\"hola\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void rutasDeLaApiProtegidasYFrontendPublico() throws Exception {
        // Cualquier ruta de la API no declarada como pública exige token
        mvc.perform(get("/api/ruta-que-no-existe")).andExpect(status().isUnauthorized());
        // Las rutas del frontend no exigen token (en desarrollo no hay index.html: 404, no 401)
        mvc.perform(get("/assets/app.js")).andExpect(status().isNotFound());
    }
}

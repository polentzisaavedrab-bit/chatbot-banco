package cl.tain.chatbot.cliente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import cl.tain.chatbot.auth.JwtService;
import cl.tain.chatbot.auth.Usuario;
import cl.tain.chatbot.auth.UsuarioRepository;

@SpringBootTest
@AutoConfigureMockMvc
class ClienteControllerTest {

    private static final String URL = "/api/clientes/me/datos";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private JwtService jwt;
    @Autowired
    private JdbcTemplate jdbc;

    private Usuario usuario;
    private String token;

    @BeforeEach
    void nuevoUsuario() {
        usuario = ClientesDePrueba.crearUsuario(usuarios, "Ana Pérez");
        token = "Bearer " + jwt.emitir(usuario).token();
    }

    private ResultActions guardar(String json) throws Exception {
        return mvc.perform(put(URL).header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String json(String fecha, String telefono, boolean acepta) {
        return """
            {"fechaNacimiento":"%s","telefono":"%s","direccion":"Av. Siempre Viva 742","comuna":"Providencia",
             "region":"Metropolitana de Santiago","ocupacion":"Ingeniera","ingresoMensual":1500000,
             "aceptaTratamientoDatos":%s}""".formatted(fecha, telefono, acepta);
    }

    @Test
    void requiereIniciarSesion() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(json("1990-01-01", "912345678", true)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void guardaYEntregaLosDatosDelPropioCliente() throws Exception {
        mvc.perform(get(URL).header("Authorization", token)).andExpect(status().isNotFound());

        guardar(json("1990-05-20", "9 1234 5678", true))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.telefono").value("+56 9 1234 5678"))
            .andExpect(jsonPath("$.rut").value(usuario.getRut()));

        mvc.perform(get(URL).header("Authorization", token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nombre").value("Ana Pérez"))
            .andExpect(jsonPath("$.direccion").value("Av. Siempre Viva 742"))
            .andExpect(jsonPath("$.ingresoMensual").value(1500000));
    }

    @Test
    void enLaBaseDeDatosQuedanCifrados() throws Exception {
        guardar(json("1990-05-20", "+56912345678", true)).andExpect(status().isOk());

        var fila = jdbc.queryForMap(
            "select telefono, direccion, ingreso_mensual, fecha_nacimiento from cliente where usuario_id = ?",
            usuario.getId());
        assertThat(fila.values()).allSatisfy(v -> assertThat(v.toString()).startsWith("v1:"));
        assertThat(fila.get("DIRECCION").toString()).doesNotContain("Siempre");
        assertThat(fila.get("INGRESO_MENSUAL").toString()).doesNotContain("1500000");
    }

    @Test
    void validaLosDatos() throws Exception {
        guardar(json("1990-05-20", "12345", true))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errores.telefono").exists());
        guardar(json("1990-05-20", "912345678", false))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errores.aceptaTratamientoDatos").exists());
        String menor = LocalDate.now().minusYears(17).toString();
        guardar(json(menor, "912345678", true))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("Debes ser mayor de 18 años para contratar productos."));
    }
}

package cl.tain.chatbot.contrato;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import cl.tain.chatbot.auth.JwtService;
import cl.tain.chatbot.auth.Usuario;
import cl.tain.chatbot.auth.UsuarioRepository;
import cl.tain.chatbot.chat.ResumenVenta;
import cl.tain.chatbot.cliente.ClienteService;
import cl.tain.chatbot.cliente.ClientesDePrueba;
import cl.tain.chatbot.producto.ProductoService;

@SpringBootTest
@AutoConfigureMockMvc
class ContratoControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private ClienteService clientes;
    @Autowired
    private ContratoService contratos;
    @Autowired
    private ProductoService productos;
    @Autowired
    private JwtService jwt;
    @Autowired
    private JdbcTemplate jdbc;

    private String token;
    private String folio;

    @BeforeEach
    void contratoPendiente() {
        Usuario ana = ClientesDePrueba.crearUsuario(usuarios, "Ana María Pérez");
        clientes.guardar(ana.getId(), ClientesDePrueba.datos(1_500_000));
        token = "Bearer " + jwt.emitir(ana).token();
        folio = contratos.crearBorrador(ana.getId(), productos.obtener("credito-consumo"), List.of(
            new ResumenVenta.Linea("Monto solicitado", "$2.000.000"),
            new ResumenVenta.Linea("Cuota mensual", "$100.332")));
    }

    private ResultActions firmar(String imagen, boolean acepta) throws Exception {
        String json = """
            {"firmaImagen":"%s","aceptaCondiciones":%s}""".formatted(imagen, acepta);
        return mvc.perform(post("/api/contratos/" + folio + "/firma").header("Authorization", token)
            .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private byte[] pdf() throws Exception {
        return mvc.perform(get("/api/contratos/" + folio + "/pdf").header("Authorization", token))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF))
            .andReturn().getResponse().getContentAsByteArray();
    }

    private static String texto(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(doc);
        }
    }

    private ResultActions verificar(byte[] pdf) throws Exception {
        return mvc.perform(multipart("/api/contratos/verificar")
            .file(new MockMultipartFile("archivo", "contrato.pdf", "application/pdf", pdf)));
    }

    @Test
    void borradorConMarcaDeAguaYDatosDelTitular() throws Exception {
        String texto = texto(pdf());
        assertThat(texto).contains("CONTRATO DE CRÉDITO DE CONSUMO", "BORRADOR", "Ana María Pérez",
            "Av. Siempre Viva 742", "$2.000.000", "Ley N° 18.010", folio);
    }

    @Test
    void soloElDuenoPuedeVerElContrato() throws Exception {
        mvc.perform(get("/api/contratos/" + folio + "/pdf")).andExpect(status().isUnauthorized());
        Usuario otro = ClientesDePrueba.crearUsuario(usuarios, "Otra Persona");
        mvc.perform(get("/api/contratos/" + folio + "/pdf").header("Authorization", "Bearer " + jwt.emitir(otro).token()))
            .andExpect(status().isNotFound());
    }

    @Test
    void firmaVaciaOSinAceptarSeRechaza() throws Exception {
        firmar(ClientesDePrueba.firmaPng(false), true)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("La firma está vacía. Dibuja tu firma en el recuadro."));
        firmar(ClientesDePrueba.firmaPng(true), false)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errores.aceptaCondiciones").exists());
        firmar("data:image/png;base64,no-es-imagen", true).andExpect(status().isBadRequest());
    }

    @Test
    void firmaSellaElPdfYSePuedeVerificar() throws Exception {
        firmar(ClientesDePrueba.firmaPng(true), true)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado").value("FIRMADO"))
            .andExpect(jsonPath("$.hashSha256").value(org.hamcrest.Matchers.matchesPattern("[0-9a-f]{64}")));
        firmar(ClientesDePrueba.firmaPng(true), true).andExpect(status().isConflict());

        byte[] firmado = pdf();
        assertThat(texto(firmado)).contains("Firmado electrónicamente").doesNotContain("BORRADOR");
        // El mismo PDF se entrega siempre (no se regenera)
        assertThat(pdf()).isEqualTo(firmado);

        // La verificación es pública (sin token)
        verificar(firmado)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.valido").value(true))
            .andExpect(jsonPath("$.folio").value(folio))
            .andExpect(jsonPath("$.titular").value("Ana M. P."));

        byte[] alterado = firmado.clone();
        alterado[alterado.length / 2] ^= 1;
        verificar(alterado)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.valido").value(false));

        // El PDF guardado en la base de datos está cifrado
        String columna = jdbc.queryForObject("select pdf from contrato where folio = ?", String.class, folio);
        assertThat(columna).startsWith("v1:").doesNotContain("PDF");
    }

    @Test
    void clavePublicaDisponible() throws Exception {
        mvc.perform(get("/api/contratos/clave-publica"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.startsWith("-----BEGIN PUBLIC KEY-----")));
    }
}

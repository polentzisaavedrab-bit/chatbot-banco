package cl.tain.chatbot.contrato;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import cl.tain.chatbot.chat.ResumenVenta;
import cl.tain.chatbot.cliente.DatosPersonalesDto;
import cl.tain.chatbot.producto.TipoProducto;

/** Pruebas del PDF sin levantar Spring. */
class ContratoPdfGeneratorTest {

    private final ContratoPdfGenerator generador = new ContratoPdfGenerator("https://banco.test");

    private static DatosPersonalesDto titular(String direccion) {
        return new DatosPersonalesDto("12345678-5", "Ana Pérez", "ana@correo.cl", LocalDate.of(1990, 1, 1),
            "+56 9 1234 5678", direccion, "Ñuñoa", "Metropolitana de Santiago", "Ingeniera", 1_000_000L, Instant.now());
    }

    private static Contrato contrato(TipoProducto tipo, int lineas) {
        Contrato c = new Contrato();
        c.setFolio("00000000-0000-0000-0000-000000000001");
        c.setProductoNombre("Producto " + tipo);
        c.setTipoProducto(tipo);
        List<ResumenVenta.Linea> l = new ArrayList<>();
        for (int i = 1; i <= lineas; i++) {
            l.add(new ResumenVenta.Linea("Condición " + i, "Valor " + i));
        }
        c.setLineasCondiciones(l);
        return c;
    }

    private static String texto(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(doc);
        }
    }

    private static int paginas(byte[] pdf) throws IOException {
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            return doc.getNumberOfPages();
        }
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
        "CREDITO   | cuotas mensuales",
        "TARJETA   | estado de cuenta mensual",
        "CUENTA    | tarjeta de débito",
        "INVERSION | no podrá retirarse antes de su vencimiento",
    })
    void clausulasSegunElTipoDeProducto(TipoProducto tipo, String clausula) throws IOException {
        String texto = texto(generador.generar(contrato(tipo, 3), titular("Los Alerces 123"), null, null));
        assertThat(texto).contains(clausula, "BORRADOR", "Ley N° 19.799", "https://banco.test/verificar");
    }

    @Test
    void contratoLargoOcupaVariasPaginas() throws IOException {
        byte[] pdf = generador.generar(contrato(TipoProducto.CREDITO, 60), titular("Los Alerces 123"), null, null);
        assertThat(paginas(pdf)).isGreaterThan(1);
        assertThat(texto(pdf)).contains("Página 2 de").contains("Condición 60");
    }

    @Test
    void caracteresNoImprimiblesSeReemplazan() throws IOException {
        // La fuente estándar del PDF no tiene emojis: se reemplazan por "?" en vez de fallar
        String texto = texto(generador.generar(contrato(TipoProducto.CUENTA, 1), titular("Casa 🏠 azul"), null, null));
        assertThat(texto).contains("Casa ? azul");
    }

    @Test
    void contratoFirmadoIncluyeLaFirma() throws IOException {
        BufferedImage firma = new BufferedImage(300, 100, BufferedImage.TYPE_INT_ARGB);
        firma.getGraphics().drawLine(10, 50, 290, 50);
        String texto = texto(generador.generar(contrato(TipoProducto.CUENTA, 2), titular("Los Alerces 123"),
            firma, Instant.parse("2026-12-07T15:30:00Z")));
        assertThat(texto).contains("Firmado electrónicamente el 07-12-2026 12:30:00").doesNotContain("BORRADOR");
    }
}

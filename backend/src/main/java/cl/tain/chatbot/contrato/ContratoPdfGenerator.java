package cl.tain.chatbot.contrato;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.util.Matrix;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import cl.tain.chatbot.chat.ResumenVenta;
import cl.tain.chatbot.cliente.DatosPersonalesDto;
import cl.tain.chatbot.common.Rut;
import cl.tain.chatbot.producto.TipoProducto;

/**
 * Genera el contrato en PDF (Apache PDFBox): partes, condiciones del producto, cláusulas y firma.
 * El borrador lleva una marca de agua "BORRADOR"; el definitivo incluye la imagen de la firma del cliente.
 */
@Component
public class ContratoPdfGenerator {

    static final ZoneId ZONA = ZoneId.of("America/Santiago");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.of("es", "CL"));
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss 'hrs.'");

    private static final float MARGEN = 56;
    private static final float ANCHO = PDRectangle.A4.getWidth() - 2 * MARGEN;
    private static final PDType1Font NORMAL = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font NEGRITA = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    private static final float[] AZUL = {11 / 255f, 61 / 255f, 145 / 255f};

    private final String urlVerificacion;

    public ContratoPdfGenerator(@Value("${app.frontend-url}") String urlFrontend) {
        this.urlVerificacion = urlFrontend + "/verificar";
    }

    /**
     * @param firma     imagen de la firma del cliente, o null para el borrador
     * @param firmadoEn momento de la firma, o null para el borrador
     */
    public byte[] generar(Contrato contrato, DatosPersonalesDto titular, BufferedImage firma, Instant firmadoEn) {
        boolean borrador = firma == null;
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            PDDocumentInformation info = doc.getDocumentInformation();
            info.setTitle("Contrato " + contrato.getProductoNombre() + " - " + contrato.getFolio());
            info.setAuthor("Banco TAIN");

            Escritor e = new Escritor(doc);
            encabezado(e, contrato, borrador ? contrato.getCreadoEn() : firmadoEn);
            partes(e, titular);
            condiciones(e, contrato.lineasCondiciones());
            clausulas(e, contrato.getTipoProducto());
            if (borrador) {
                e.titulo("5. FIRMA");
                e.parrafo("Este documento es un borrador para revisión. No tiene validez hasta que el Cliente lo firme "
                    + "en el canal digital del Banco.", NORMAL, 10);
            } else {
                bloqueFirma(e, doc, titular, firma, firmadoEn);
            }
            e.cerrar();

            piesDePagina(doc, contrato.getFolio(), borrador);
            doc.save(salida);
            return salida.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo generar el contrato", ex);
        }
    }

    // ------------------------------------------------------------------ secciones

    private void encabezado(Escritor e, Contrato c, Instant fecha) throws IOException {
        e.texto("BANCO TAIN", NEGRITA, 18, MARGEN, AZUL);
        e.textoDerecha("Folio: " + c.getFolio(), NORMAL, 8);
        e.y -= 24;
        e.texto("CONTRATO DE " + c.getProductoNombre().toUpperCase(Locale.ROOT), NEGRITA, 14, MARGEN, null);
        e.y -= 16;
        e.texto("Santiago, " + FECHA.format(fecha.atZone(ZONA)), NORMAL, 10, MARGEN, null);
        e.y -= 10;
        e.linea();
        e.y -= 18;
    }

    private void partes(Escritor e, DatosPersonalesDto t) throws IOException {
        e.titulo("1. PARTES");
        e.parrafo("De una parte, BANCO TAIN S.A. (en adelante, \"el Banco\"), y de la otra, " + t.nombre()
            + ", RUT " + Rut.formatear(t.rut()) + ", con domicilio en " + t.direccionCompleta()
            + ", correo electrónico " + t.email() + " y teléfono " + t.telefono()
            + " (en adelante, \"el Cliente\"), acuerdan el presente contrato, celebrado a distancia "
            + "a través del canal digital del Banco.", NORMAL, 10);
    }

    private void condiciones(Escritor e, List<ResumenVenta.Linea> lineas) throws IOException {
        e.titulo("2. CONDICIONES DEL PRODUCTO");
        for (ResumenVenta.Linea l : lineas) {
            e.asegurar(16);
            e.texto(l.etiqueta(), NORMAL, 10, MARGEN + 8, null);
            e.textoDerecha(l.valor(), NEGRITA, 10);
            e.y -= 15;
        }
        e.y -= 6;
    }

    private void clausulas(Escritor e, TipoProducto tipo) throws IOException {
        e.titulo("3. OBLIGACIONES ESPECÍFICAS");
        List<String> especificas = switch (tipo) {
            case CREDITO -> List.of(
                "El Banco abonará el monto del crédito en la cuenta que indique el Cliente dentro de 2 días hábiles.",
                "El Cliente pagará el crédito en cuotas mensuales, iguales y sucesivas, según las condiciones indicadas.",
                "El Cliente podrá pagar anticipadamente el crédito, en forma total o parcial, conforme a la Ley N° 18.010.",
                "En caso de mora se aplicará el interés máximo convencional vigente sobre las cuotas impagas.");
            case TARJETA -> List.of(
                "El Banco emitirá una tarjeta de crédito con el cupo indicado, que se enviará al domicilio del Cliente.",
                "El Cliente recibirá un estado de cuenta mensual y deberá pagar al menos el monto mínimo informado.",
                "La comisión de mantención se cobrará mensualmente mientras la tarjeta esté vigente.",
                "Ante pérdida o robo, el Cliente deberá bloquear la tarjeta de inmediato en los canales del Banco.");
            case CUENTA -> List.of(
                "El Banco abrirá una cuenta vista a nombre del Cliente, sin costo de mantención.",
                "El Cliente recibirá una tarjeta de débito asociada a la cuenta.",
                "El Cliente podrá realizar depósitos, giros, transferencias y pagos dentro de los límites informados.");
            case INVERSION -> List.of(
                "El Cliente depositará el monto indicado, que el Banco restituirá con los intereses pactados al vencimiento.",
                "El depósito no podrá retirarse antes de su vencimiento.",
                "Al vencimiento, si el Cliente no da otras instrucciones, el capital y los intereses se abonarán en su cuenta.");
        };
        numerar(e, especificas);

        e.titulo("4. DISPOSICIONES GENERALES");
        numerar(e, List.of(
            "El Cliente declara que los datos entregados son verídicos y se obliga a informar cualquier cambio.",
            "El Cliente autoriza el tratamiento de sus datos personales para la ejecución de este contrato, "
                + "conforme a la Ley N° 19.628. El Banco los resguarda cifrados.",
            "Por tratarse de un contrato a distancia, el Cliente podrá retractarse dentro de los 10 días siguientes "
                + "a su firma, según la Ley N° 19.496 sobre protección de los derechos de los consumidores.",
            "Las partes aceptan la firma electrónica de este documento conforme a la Ley N° 19.799. "
                + "El Banco sella el documento con su firma digital (RSA / SHA-256) para garantizar su integridad."));
    }

    private void numerar(Escritor e, List<String> textos) throws IOException {
        for (int i = 0; i < textos.size(); i++) {
            e.parrafo((char) ('a' + i) + ") " + textos.get(i), NORMAL, 10);
            e.y += 4;
        }
        e.y -= 6;
    }

    private void bloqueFirma(Escritor e, PDDocument doc, DatosPersonalesDto t, BufferedImage firma, Instant firmadoEn)
        throws IOException {
        e.titulo("5. FIRMA");
        e.asegurar(150);
        PDImageXObject imagen = LosslessFactory.createFromImage(doc, firma);
        float escala = Math.min(200f / firma.getWidth(), 80f / firma.getHeight());
        float w = firma.getWidth() * escala;
        float h = firma.getHeight() * escala;
        e.cs.drawImage(imagen, MARGEN, e.y - h, w, h);
        e.y -= h + 4;
        e.cs.setLineWidth(0.5f);
        e.cs.moveTo(MARGEN, e.y);
        e.cs.lineTo(MARGEN + 220, e.y);
        e.cs.stroke();
        e.y -= 14;
        e.texto(t.nombre(), NEGRITA, 10, MARGEN, null);
        e.y -= 13;
        e.texto("RUT " + Rut.formatear(t.rut()), NORMAL, 9, MARGEN, null);
        e.y -= 13;
        e.texto("Firmado electrónicamente el " + FECHA_HORA.format(firmadoEn.atZone(ZONA)), NORMAL, 9, MARGEN, null);
        e.y -= 13;
        e.texto("Identidad verificada con RUT y contraseña en el canal digital del Banco.", NORMAL, 9, MARGEN, null);
        e.y -= 13;
    }

    private void piesDePagina(PDDocument doc, String folio, boolean borrador) throws IOException {
        int total = doc.getNumberOfPages();
        for (int i = 0; i < total; i++) {
            PDPage pagina = doc.getPage(i);
            try (PDPageContentStream cs = new PDPageContentStream(doc, pagina, PDPageContentStream.AppendMode.APPEND, true, true)) {
                if (borrador) {
                    PDExtendedGraphicsState transparencia = new PDExtendedGraphicsState();
                    transparencia.setNonStrokingAlphaConstant(0.12f);
                    cs.saveGraphicsState();
                    cs.setGraphicsStateParameters(transparencia);
                    cs.setNonStrokingColor(0.8f, 0f, 0f);
                    cs.beginText();
                    cs.setFont(NEGRITA, 90);
                    cs.setTextMatrix(Matrix.getRotateInstance(Math.toRadians(45), 130, 230));
                    cs.showText("BORRADOR");
                    cs.endText();
                    cs.restoreGraphicsState();
                }
                cs.setNonStrokingColor(0.45f, 0.45f, 0.45f);
                String pie = "Folio " + folio + "  ·  Página " + (i + 1) + " de " + total
                    + "  ·  Verifique este documento en " + urlVerificacion;
                cs.beginText();
                cs.setFont(NORMAL, 7);
                cs.newLineAtOffset(MARGEN, 30);
                cs.showText(seguro(pie, NORMAL));
                cs.endText();
            }
        }
    }

    // ------------------------------------------------------------------ utilidades de escritura

    /** Reemplaza caracteres que la fuente estándar no puede dibujar (por ejemplo, emojis). */
    static String seguro(String texto, PDType1Font fuente) {
        try {
            fuente.encode(texto);
            return texto;
        } catch (IllegalArgumentException | IOException e) {
            StringBuilder sb = new StringBuilder();
            texto.codePoints().forEach(cp -> {
                String c = new String(Character.toChars(cp));
                try {
                    fuente.encode(c);
                    sb.append(c);
                } catch (IllegalArgumentException | IOException ex) {
                    sb.append('?');
                }
            });
            return sb.toString();
        }
    }

    private static float ancho(String texto, PDType1Font fuente, float tamano) throws IOException {
        return fuente.getStringWidth(texto) / 1000 * tamano;
    }

    /** Escribe de arriba hacia abajo, creando páginas nuevas cuando se acaba el espacio. */
    private static final class Escritor {

        private final PDDocument doc;
        private PDPageContentStream cs;
        private float y;

        Escritor(PDDocument doc) throws IOException {
            this.doc = doc;
            nuevaPagina();
        }

        void nuevaPagina() throws IOException {
            if (cs != null) {
                cs.close();
            }
            PDPage pagina = new PDPage(PDRectangle.A4);
            doc.addPage(pagina);
            cs = new PDPageContentStream(doc, pagina);
            y = PDRectangle.A4.getHeight() - MARGEN;
        }

        void asegurar(float alto) throws IOException {
            if (y - alto < MARGEN + 20) {
                nuevaPagina();
            }
        }

        void texto(String texto, PDType1Font fuente, float tamano, float x, float[] color) throws IOException {
            if (color != null) {
                cs.setNonStrokingColor(color[0], color[1], color[2]);
            }
            cs.beginText();
            cs.setFont(fuente, tamano);
            cs.newLineAtOffset(x, y);
            cs.showText(seguro(texto, fuente));
            cs.endText();
            if (color != null) {
                cs.setNonStrokingColor(0f, 0f, 0f);
            }
        }

        void textoDerecha(String texto, PDType1Font fuente, float tamano) throws IOException {
            String limpio = seguro(texto, fuente);
            texto(limpio, fuente, tamano, MARGEN + ANCHO - ancho(limpio, fuente, tamano), null);
        }

        void titulo(String texto) throws IOException {
            asegurar(40);
            texto(texto, NEGRITA, 11, MARGEN, AZUL);
            y -= 17;
        }

        /** Párrafo con ajuste de línea automático. */
        void parrafo(String texto, PDType1Font fuente, float tamano) throws IOException {
            String limpio = seguro(texto, fuente);
            float interlineado = tamano * 1.4f;
            List<String> lineas = new ArrayList<>();
            StringBuilder actual = new StringBuilder();
            for (String palabra : limpio.split(" ")) {
                String prueba = actual.isEmpty() ? palabra : actual + " " + palabra;
                if (ancho(prueba, fuente, tamano) > ANCHO && !actual.isEmpty()) {
                    lineas.add(actual.toString());
                    actual = new StringBuilder(palabra);
                } else {
                    actual = new StringBuilder(prueba);
                }
            }
            lineas.add(actual.toString());
            for (String linea : lineas) {
                asegurar(interlineado);
                texto(linea, fuente, tamano, MARGEN, null);
                y -= interlineado;
            }
            y -= 6;
        }

        void linea() throws IOException {
            cs.setStrokingColor(AZUL[0], AZUL[1], AZUL[2]);
            cs.setLineWidth(1.2f);
            cs.moveTo(MARGEN, y);
            cs.lineTo(MARGEN + ANCHO, y);
            cs.stroke();
            cs.setStrokingColor(0f, 0f, 0f);
        }

        void cerrar() throws IOException {
            cs.close();
        }
    }
}

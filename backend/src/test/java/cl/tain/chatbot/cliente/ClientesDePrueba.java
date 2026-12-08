package cl.tain.chatbot.cliente;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.Base64;

import javax.imageio.ImageIO;
import java.util.concurrent.ThreadLocalRandom;

import cl.tain.chatbot.auth.Usuario;
import cl.tain.chatbot.auth.UsuarioRepository;
import cl.tain.chatbot.common.Rut;

/** Utilidades para crear usuarios y datos personales en las pruebas. */
public final class ClientesDePrueba {

    private ClientesDePrueba() {
    }

    /** RUT válido al azar, para que cada prueba use un usuario distinto. */
    public static String rutAlAzar() {
        String numero = String.valueOf(ThreadLocalRandom.current().nextInt(10_000_000, 25_000_000));
        return numero + "-" + Rut.calcularDigito(numero);
    }

    public static Usuario crearUsuario(UsuarioRepository repo, String nombre) {
        Usuario u = new Usuario();
        u.setRut(rutAlAzar());
        u.setNombre(nombre);
        u.setEmail(u.getRut() + "@correo.cl");
        u.setPasswordHash("$2a$10$hashDePruebaNoUsado");
        return repo.save(u);
    }

    public static DatosPersonalesRequest datos(long ingreso) {
        return new DatosPersonalesRequest(LocalDate.of(1990, 5, 20), "+56912345678", "Av. Siempre Viva 742",
            "Providencia", "Metropolitana de Santiago", "Ingeniera", ingreso, true);
    }

    /** Firma dibujada como la envía el navegador ("data:image/png;base64,..."). */
    public static String firmaPng(boolean conTrazo) {
        BufferedImage img = new BufferedImage(400, 150, BufferedImage.TYPE_INT_ARGB);
        if (conTrazo) {
            Graphics2D g = img.createGraphics();
            g.setColor(new Color(11, 31, 77));
            g.setStroke(new BasicStroke(3));
            g.drawLine(20, 100, 120, 40);
            g.drawLine(120, 40, 200, 110);
            g.drawLine(200, 110, 360, 50);
            g.dispose();
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(img, "png", out);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

package cl.tain.chatbot.contrato;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.tain.chatbot.auth.UsuarioRepository;
import cl.tain.chatbot.chat.ResumenVenta;
import cl.tain.chatbot.cliente.ClienteService;
import cl.tain.chatbot.cliente.DatosPersonalesDto;
import cl.tain.chatbot.producto.Producto;

/**
 * Ciclo de vida del contrato: borrador, firma del cliente, sello digital del banco y verificación.
 */
@Service
public class ContratoService {

    private static final Logger log = LoggerFactory.getLogger(ContratoService.class);
    private static final String PREFIJO_PNG = "data:image/png;base64,";
    private static final int MAX_LADO_FIRMA = 2000;
    /** Píxeles con tinta mínimos para considerar que hay una firma y no un lienzo vacío. */
    private static final int MIN_PIXELES_FIRMA = 50;

    private final ContratoRepository contratos;
    private final UsuarioRepository usuarios;
    private final ClienteService clientes;
    private final ContratoPdfGenerator pdf;
    private final FirmaDigitalService firmaDigital;

    public ContratoService(ContratoRepository contratos, UsuarioRepository usuarios, ClienteService clientes,
                           ContratoPdfGenerator pdf, FirmaDigitalService firmaDigital) {
        this.contratos = contratos;
        this.usuarios = usuarios;
        this.clientes = clientes;
        this.pdf = pdf;
        this.firmaDigital = firmaDigital;
    }

    /** Crea el contrato pendiente de firma con las condiciones del resumen de venta. */
    @Transactional
    public String crearBorrador(Long usuarioId, Producto producto, List<ResumenVenta.Linea> condiciones) {
        Contrato c = new Contrato();
        c.setFolio(UUID.randomUUID().toString());
        c.setUsuario(usuarios.getReferenceById(usuarioId));
        c.setProductoCodigo(producto.getCodigo());
        c.setProductoNombre(producto.getNombre());
        c.setTipoProducto(producto.getTipo());
        c.setLineasCondiciones(condiciones);
        contratos.save(c);
        log.info("AUDITORIA contrato creado folio={} usuarioId={}", c.getFolio(), usuarioId);
        return c.getFolio();
    }

    @Transactional(readOnly = true)
    public ContratoDto obtener(String folio, Long usuarioId) {
        return ContratoDto.from(delUsuario(folio, usuarioId));
    }

    @Transactional(readOnly = true)
    public boolean estaFirmado(String folio) {
        return folio != null && contratos.findByFolio(folio)
            .map(c -> c.getEstado() == EstadoContrato.FIRMADO).orElse(false);
    }

    /** PDF firmado si ya se firmó; si no, un borrador generado con los datos actuales del cliente. */
    @Transactional(readOnly = true)
    public byte[] pdf(String folio, Long usuarioId) {
        Contrato c = delUsuario(folio, usuarioId);
        if (c.getEstado() == EstadoContrato.FIRMADO) {
            return c.getPdf();
        }
        if (c.getEstado() == EstadoContrato.ANULADO) {
            throw new ResponseStatusException(HttpStatus.GONE, "Este contrato fue anulado.");
        }
        return pdf.generar(c, titular(usuarioId), null, null);
    }

    /**
     * El cliente firma: se genera el PDF definitivo con su firma, se calcula su hash SHA-256
     * y el banco lo sella con su firma RSA.
     */
    @Transactional
    public ContratoDto firmar(String folio, Long usuarioId, FirmaRequest request, String ip) {
        Contrato c = delUsuario(folio, usuarioId);
        if (c.getEstado() != EstadoContrato.PENDIENTE_FIRMA) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, c.getEstado() == EstadoContrato.FIRMADO
                ? "Este contrato ya está firmado." : "Este contrato fue anulado.");
        }
        BufferedImage imagenFirma = leerFirma(request.firmaImagen());
        Instant ahora = Instant.now();
        byte[] documento = pdf.generar(c, titular(usuarioId), imagenFirma, ahora);

        c.setPdf(documento);
        c.setHashSha256(FirmaDigitalService.sha256(documento));
        c.setFirmaBanco(firmaDigital.firmar(documento));
        c.setFirmadoEn(ahora);
        c.setIpFirma(ip);
        c.setEstado(EstadoContrato.FIRMADO);
        log.info("AUDITORIA contrato firmado folio={} usuarioId={} sha256={}", folio, usuarioId, c.getHashSha256());
        return ContratoDto.from(c);
    }

    @Transactional
    public void anular(String folio) {
        contratos.findByFolio(folio)
            .filter(c -> c.getEstado() == EstadoContrato.PENDIENTE_FIRMA)
            .ifPresent(c -> {
                c.setEstado(EstadoContrato.ANULADO);
                log.info("AUDITORIA contrato anulado folio={}", folio);
            });
    }

    /**
     * Verifica un PDF: debe coincidir byte a byte (mismo hash) con un contrato firmado
     * y la firma RSA del banco debe ser válida. Un solo cambio en el archivo hace que falle.
     */
    @Transactional(readOnly = true)
    public VerificacionDto verificar(byte[] documento) {
        String hash = FirmaDigitalService.sha256(documento);
        Optional<Contrato> encontrado = contratos.findByHashSha256(hash);
        if (encontrado.isEmpty()) {
            return VerificacionDto.invalido(
                "El documento no corresponde a ningún contrato firmado por el banco, o fue modificado.", hash);
        }
        Contrato c = encontrado.get();
        if (!firmaDigital.verificar(documento, c.getFirmaBanco())) {
            return VerificacionDto.invalido("La firma digital del banco no es válida para este documento.", hash);
        }
        return new VerificacionDto(true, "Documento auténtico: firmado y sin modificaciones.", c.getFolio(),
            c.getProductoNombre(), abreviar(c.getUsuario().getNombre()), c.getFirmadoEn(), hash);
    }

    // ------------------------------------------------------------------ utilidades

    /** Contrato del usuario; si no existe o es de otra persona responde 404 (sin revelar que existe). */
    private Contrato delUsuario(String folio, Long usuarioId) {
        return contratos.findByFolio(folio)
            .filter(c -> c.getUsuario().getId().equals(usuarioId))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contrato no encontrado."));
    }

    private DatosPersonalesDto titular(Long usuarioId) {
        return clientes.obtener(usuarioId).orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
            "Completa tus datos personales antes de ver el contrato."));
    }

    /** Decodifica y valida la imagen PNG de la firma. */
    static BufferedImage leerFirma(String dataUrl) {
        if (!dataUrl.startsWith(PREFIJO_PNG)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La firma debe ser una imagen PNG.");
        }
        BufferedImage imagen;
        try {
            byte[] bytes = Base64.getDecoder().decode(dataUrl.substring(PREFIJO_PNG.length()));
            imagen = ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (IllegalArgumentException | IOException e) {
            imagen = null;
        }
        if (imagen == null || imagen.getWidth() > MAX_LADO_FIRMA || imagen.getHeight() > MAX_LADO_FIRMA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La imagen de la firma no es válida.");
        }
        if (pixelesConTinta(imagen) < MIN_PIXELES_FIRMA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La firma está vacía. Dibuja tu firma en el recuadro.");
        }
        return imagen;
    }

    private static int pixelesConTinta(BufferedImage imagen) {
        int cuenta = 0;
        for (int x = 0; x < imagen.getWidth(); x++) {
            for (int y = 0; y < imagen.getHeight(); y++) {
                int argb = imagen.getRGB(x, y);
                int alfa = argb >>> 24;
                int brillo = ((argb >> 16 & 0xff) + (argb >> 8 & 0xff) + (argb & 0xff)) / 3;
                if (alfa > 64 && brillo < 200) {
                    cuenta++;
                }
            }
        }
        return cuenta;
    }

    /** "Ana María Pérez Soto" -> "Ana M. P. S." */
    static String abreviar(String nombre) {
        String[] partes = nombre.trim().split("\\s+");
        StringBuilder sb = new StringBuilder(partes[0]);
        for (int i = 1; i < partes.length; i++) {
            sb.append(' ').append(partes[i].charAt(0)).append('.');
        }
        return sb.toString();
    }
}

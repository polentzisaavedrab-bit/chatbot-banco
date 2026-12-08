package cl.tain.chatbot.cliente;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.tain.chatbot.auth.Usuario;
import cl.tain.chatbot.auth.UsuarioRepository;

/** Guarda y entrega los datos personales del cliente (cifrados en la base de datos). */
@Service
public class ClienteService {

    private static final Logger log = LoggerFactory.getLogger(ClienteService.class);
    static final int EDAD_MINIMA = 18;

    private final ClienteRepository clientes;
    private final UsuarioRepository usuarios;
    private final Clock clock = Clock.systemDefaultZone();

    public ClienteService(ClienteRepository clientes, UsuarioRepository usuarios) {
        this.clientes = clientes;
        this.usuarios = usuarios;
    }

    @Transactional(readOnly = true)
    public Optional<DatosPersonalesDto> obtener(Long usuarioId) {
        return clientes.findByUsuarioId(usuarioId).map(DatosPersonalesDto::from);
    }

    /** Crea o actualiza los datos del cliente dueño del token. */
    @Transactional
    public DatosPersonalesDto guardar(Long usuarioId, DatosPersonalesRequest r) {
        if (Period.between(r.fechaNacimiento(), LocalDate.now(clock)).getYears() < EDAD_MINIMA) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Debes ser mayor de " + EDAD_MINIMA + " años para contratar productos.");
        }
        Usuario usuario = usuarios.findById(usuarioId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Cliente c = clientes.findByUsuarioId(usuarioId).orElseGet(() -> {
            Cliente nuevo = new Cliente();
            nuevo.setUsuario(usuario);
            return nuevo;
        });
        Instant ahora = Instant.now(clock);
        c.setFechaNacimiento(r.fechaNacimiento());
        c.setTelefono(normalizarTelefono(r.telefono()));
        c.setDireccion(r.direccion().trim());
        c.setComuna(r.comuna().trim());
        c.setRegion(r.region().trim());
        c.setOcupacion(r.ocupacion().trim());
        c.setIngresoMensual(r.ingresoMensual());
        c.setConsentimientoEn(ahora);
        c.setActualizadoEn(ahora);
        clientes.save(c);
        // No se registran los datos en sí, solo que se modificaron
        log.info("AUDITORIA datos personales actualizados usuarioId={}", usuarioId);
        return DatosPersonalesDto.from(c);
    }

    /** "+56912345678", "9 1234 5678" o "912345678" -> "+56 9 1234 5678". */
    static String normalizarTelefono(String telefono) {
        String digitos = telefono.replaceAll("\\D", "");
        if (digitos.startsWith("56")) {
            digitos = digitos.substring(2);
        }
        return "+56 " + digitos.charAt(0) + " " + digitos.substring(1, 5) + " " + digitos.substring(5);
    }
}

package cl.tain.chatbot.auth;

import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.tain.chatbot.common.Rut;

/**
 * Registro e inicio de sesión.
 * - Las contraseñas se guardan con BCrypt (hash con sal, nunca en texto plano).
 * - Tras 5 intentos fallidos la cuenta se bloquea 15 minutos (protección contra fuerza bruta).
 * - El mensaje de error es el mismo si el RUT no existe o la contraseña es incorrecta,
 *   para no revelar qué RUT están registrados.
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    static final int MAX_INTENTOS = 5;
    static final Duration BLOQUEO = Duration.ofMinutes(15);
    private static final String CREDENCIALES_INVALIDAS = "RUT o contraseña incorrectos";

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    /** Hash de una contraseña cualquiera, para comparar cuando el RUT no existe. */
    private final String hashFicticio;

    public AuthService(UsuarioRepository repository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.hashFicticio = passwordEncoder.encode("contrasena-ficticia-1");
    }

    @Transactional
    public AuthResponse registrar(RegistroRequest req) {
        String rut = Rut.normalizar(req.rut());
        if (repository.existsByRut(rut)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese RUT");
        }
        if (repository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }
        Usuario u = new Usuario();
        u.setRut(rut);
        u.setNombre(req.nombre().trim());
        u.setEmail(req.email().trim().toLowerCase());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        repository.save(u);
        log.info("AUDITORIA registro usuarioId={}", u.getId());
        return jwtService.emitir(u);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponse login(LoginRequest req) {
        String rut = Rut.normalizar(req.rut());
        Usuario u = rut == null ? null : repository.findByRut(rut).orElse(null);
        if (u == null) {
            // Se calcula un hash igual para que el tiempo de respuesta no delate si el RUT existe
            passwordEncoder.matches(req.password(), hashFicticio);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, CREDENCIALES_INVALIDAS);
        }
        Instant ahora = Instant.now();
        if (u.getBloqueadoHasta() != null && u.getBloqueadoHasta().isAfter(ahora)) {
            throw new ResponseStatusException(HttpStatus.LOCKED,
                "Tu cuenta está bloqueada temporalmente por intentos fallidos. Intenta en 15 minutos.");
        }
        if (!passwordEncoder.matches(req.password(), u.getPasswordHash())) {
            u.setIntentosFallidos(u.getIntentosFallidos() + 1);
            if (u.getIntentosFallidos() >= MAX_INTENTOS) {
                u.setBloqueadoHasta(ahora.plus(BLOQUEO));
                u.setIntentosFallidos(0);
                log.warn("AUDITORIA cuenta bloqueada usuarioId={}", u.getId());
            }
            log.info("AUDITORIA login fallido usuarioId={}", u.getId());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, CREDENCIALES_INVALIDAS);
        }
        u.setIntentosFallidos(0);
        u.setBloqueadoHasta(null);
        log.info("AUDITORIA login exitoso usuarioId={}", u.getId());
        return jwtService.emitir(u);
    }

    public UsuarioDto obtener(Long id) {
        return repository.findById(id).map(UsuarioDto::from)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión no válida"));
    }
}

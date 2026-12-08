package cl.tain.chatbot.auth;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

/**
 * Emite y verifica tokens JWT firmados con HMAC-SHA256.
 * El token lleva el id del usuario (subject), su RUT y su nombre, y expira a los 30 minutos.
 */
@Service
public class JwtService {

    private static final String EMISOR = "chatbot-banco-tain";

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final Duration duracion;

    public JwtService(@Value("${app.jwt.secret}") String secreto,
                      @Value("${app.jwt.duracion-minutos:30}") long duracionMinutos) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret debe tener al menos 32 bytes para HS256");
        }
        SecretKey clave = new SecretKeySpec(bytes, "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(clave));
        this.decoder = NimbusJwtDecoder.withSecretKey(clave).macAlgorithm(MacAlgorithm.HS256).build();
        this.duracion = Duration.ofMinutes(duracionMinutos);
    }

    public AuthResponse emitir(Usuario usuario) {
        Instant ahora = Instant.now();
        Instant expira = ahora.plus(duracion);
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(EMISOR)
            .subject(usuario.getId().toString())
            .issuedAt(ahora)
            .expiresAt(expira)
            .claim("rut", usuario.getRut())
            .claim("nombre", usuario.getNombre())
            .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AuthResponse(token, expira, UsuarioDto.from(usuario));
    }

    /** Verifica firma, expiración y emisor. Devuelve vacío si el token no es válido. */
    public Optional<UsuarioAutenticado> verificar(String token) {
        try {
            Jwt jwt = decoder.decode(token);
            if (!EMISOR.equals(jwt.getClaimAsString("iss"))) {
                return Optional.empty();
            }
            return Optional.of(new UsuarioAutenticado(Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("rut"), jwt.getClaimAsString("nombre")));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}

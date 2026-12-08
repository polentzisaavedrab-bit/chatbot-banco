package cl.tain.chatbot.auth;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Credenciales de un cliente. La contraseña se guarda solo como hash BCrypt. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** RUT normalizado: "12345678-5". */
    @Column(nullable = false, unique = true, length = 12)
    private String rut;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(nullable = false, length = 72)
    private String passwordHash;

    /** Intentos de inicio de sesión fallidos seguidos. */
    private int intentosFallidos;

    /** Si no es null, la cuenta está bloqueada hasta este momento. */
    private Instant bloqueadoHasta;

    @Column(nullable = false)
    private Instant creadoEn = Instant.now();
}

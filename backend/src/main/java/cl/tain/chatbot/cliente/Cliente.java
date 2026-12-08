package cl.tain.chatbot.cliente;

import java.time.Instant;
import java.time.LocalDate;

import cl.tain.chatbot.auth.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Datos personales de un cliente, necesarios para el contrato.
 * Todos los datos sensibles se guardan cifrados con AES-256-GCM: en la base de datos
 * (por ejemplo, desde la consola H2) solo se ve texto ilegible.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;

    @Convert(converter = FechaCifradaConverter.class)
    @Column(nullable = false, length = 255)
    private LocalDate fechaNacimiento;

    @Convert(converter = TextoCifradoConverter.class)
    @Column(nullable = false, length = 255)
    private String telefono;

    @Convert(converter = TextoCifradoConverter.class)
    @Column(nullable = false, length = 512)
    private String direccion;

    @Convert(converter = TextoCifradoConverter.class)
    @Column(nullable = false, length = 255)
    private String comuna;

    @Convert(converter = TextoCifradoConverter.class)
    @Column(nullable = false, length = 255)
    private String region;

    @Convert(converter = TextoCifradoConverter.class)
    @Column(nullable = false, length = 255)
    private String ocupacion;

    @Convert(converter = NumeroCifradoConverter.class)
    @Column(nullable = false, length = 255)
    private Long ingresoMensual;

    /** Momento en que el cliente autorizó el tratamiento de sus datos (Ley 19.628). */
    @Column(nullable = false)
    private Instant consentimientoEn;

    @Column(nullable = false)
    private Instant actualizadoEn;
}

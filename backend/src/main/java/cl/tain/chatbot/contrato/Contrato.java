package cl.tain.chatbot.contrato;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import cl.tain.chatbot.auth.Usuario;
import cl.tain.chatbot.chat.ResumenVenta;
import cl.tain.chatbot.cliente.BytesCifradosConverter;
import cl.tain.chatbot.producto.TipoProducto;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Contrato de un producto. Mientras está pendiente solo guarda las condiciones;
 * al firmarse guarda el PDF definitivo (cifrado), su hash SHA-256 y la firma RSA del banco.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Contrato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identificador público, difícil de adivinar (UUID). */
    @Column(nullable = false, unique = true, length = 36)
    private String folio;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Usuario usuario;

    @Column(nullable = false, length = 50)
    private String productoCodigo;

    @Column(nullable = false, length = 100)
    private String productoNombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoProducto tipoProducto;

    /** Condiciones del resumen de venta, una por línea: "etiqueta\tvalor". */
    @Column(nullable = false, length = 4000)
    private String condiciones;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoContrato estado = EstadoContrato.PENDIENTE_FIRMA;

    @Column(nullable = false)
    private Instant creadoEn = Instant.now();

    private Instant firmadoEn;

    /** Dirección IP desde la que se firmó (evidencia de la firma). */
    @Column(length = 45)
    private String ipFirma;

    /** PDF cifrado en Base64: columna de texto largo (TEXT en PostgreSQL). */
    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    @Convert(converter = BytesCifradosConverter.class)
    private byte[] pdf;

    @Column(length = 64, unique = true)
    private String hashSha256;

    @Column(length = 1024)
    private String firmaBanco;

    public List<ResumenVenta.Linea> lineasCondiciones() {
        return Arrays.stream(condiciones.split("\n"))
            .map(l -> l.split("\t", 2))
            .map(p -> new ResumenVenta.Linea(p[0], p.length > 1 ? p[1] : ""))
            .toList();
    }

    public void setLineasCondiciones(List<ResumenVenta.Linea> lineas) {
        condiciones = lineas.stream()
            .map(l -> limpiar(l.etiqueta()) + "\t" + limpiar(l.valor()))
            .collect(Collectors.joining("\n"));
    }

    private static String limpiar(String s) {
        return s.replaceAll("[\t\n\r]", " ");
    }
}

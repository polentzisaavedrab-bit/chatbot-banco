package cl.tain.chatbot.producto;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Producto financiero que el chatbot puede ofrecer y vender. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identificador legible, por ejemplo "credito-consumo". */
    @Column(nullable = false, unique = true)
    private String codigo;

    @Column(nullable = false)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoProducto tipo;

    @Column(length = 1000)
    private String descripcion;

    /** Tasa de interés anual en porcentaje (crédito) o rentabilidad anual (inversión). */
    private BigDecimal tasaAnual;

    private Long montoMinimo;
    private Long montoMaximo;
    private Integer plazoMinimoMeses;
    private Integer plazoMaximoMeses;

    /** Costo de mantención mensual en pesos. */
    private Long costoMantencion;

    @Column(length = 1000)
    private String requisitos;

    @Column(length = 1000)
    private String beneficios;

    /** Palabras separadas por coma con las que un cliente podría referirse al producto. */
    @Column(length = 500)
    private String sinonimos;
}

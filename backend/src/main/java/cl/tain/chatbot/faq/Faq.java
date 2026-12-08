package cl.tain.chatbot.faq;

import cl.tain.chatbot.producto.Producto;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Pregunta frecuente con su respuesta. Puede estar asociada a un producto. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Faq {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 300)
    private String pregunta;

    @Column(nullable = false, length = 2000)
    private String respuesta;

    /** Palabras clave separadas por coma que ayudan a reconocer la pregunta. */
    @Column(length = 500)
    private String palabrasClave;

    /** Producto al que se refiere la pregunta; nulo si es una pregunta general. */
    @ManyToOne(fetch = FetchType.EAGER)
    private Producto producto;
}

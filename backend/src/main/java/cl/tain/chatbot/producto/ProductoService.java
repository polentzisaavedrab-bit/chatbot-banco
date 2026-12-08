package cl.tain.chatbot.producto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import cl.tain.chatbot.common.Formato;
import cl.tain.chatbot.nlp.TextNormalizer;

/** Consulta de productos, detección de productos en un mensaje y simulaciones. */
@Service
public class ProductoService {

    private final ProductoRepository repository;
    private final TextNormalizer normalizer;

    public ProductoService(ProductoRepository repository, TextNormalizer normalizer) {
        this.repository = repository;
        this.normalizer = normalizer;
    }

    public List<Producto> listar() {
        return repository.findAll();
    }

    public Producto obtener(String codigo) {
        return repository.findByCodigo(codigo)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado: " + codigo));
    }

    /**
     * Detecta a qué producto se refiere el mensaje.
     * Suma las palabras que coinciden (o casi coinciden) con los sinónimos y con el nombre del producto.
     */
    public Optional<Producto> detectar(String mensaje) {
        Set<String> tokens = normalizer.tokens(mensaje);
        if (tokens.isEmpty()) {
            return Optional.empty();
        }
        record Candidato(Producto producto, int puntaje) { }
        return repository.findAll().stream()
            .map(p -> new Candidato(p, coincidencias(tokens, p)))
            .filter(c -> c.puntaje() > 0)
            .max(Comparator.comparingInt(Candidato::puntaje))
            .map(Candidato::producto);
    }

    /** Palabras que identifican al producto (sinónimos y palabras de su nombre). */
    public Set<String> palabrasIdentificadoras(Producto p) {
        Set<String> palabras = new HashSet<>(normalizer.tokensDeLista(p.getSinonimos()));
        palabras.addAll(normalizer.tokens(p.getNombre()));
        return palabras;
    }

    private int coincidencias(Set<String> tokens, Producto p) {
        Set<String> sinonimos = normalizer.tokensDeLista(p.getSinonimos());
        Set<String> nombre = normalizer.tokens(p.getNombre());
        int total = 0;
        for (String t : tokens) {
            if (normalizer.contieneSimilar(sinonimos, t)) total++;
            if (normalizer.contieneSimilar(nombre, t)) total++;
        }
        return total;
    }

    /** Lanza un error 400 si el monto está fuera del rango del producto. */
    public void validarMonto(Producto p, long monto) {
        if (p.getMontoMinimo() == null) {
            return;
        }
        if (monto < p.getMontoMinimo() || monto > p.getMontoMaximo()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El monto debe estar entre "
                + Formato.pesos(p.getMontoMinimo()) + " y " + Formato.pesos(p.getMontoMaximo()) + ".");
        }
    }

    /** Lanza un error 400 si el plazo está fuera del rango del producto. */
    public void validarPlazo(Producto p, int plazoMeses) {
        if (p.getPlazoMinimoMeses() == null) {
            return;
        }
        if (plazoMeses < p.getPlazoMinimoMeses() || plazoMeses > p.getPlazoMaximoMeses()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El plazo debe estar entre "
                + p.getPlazoMinimoMeses() + " y " + p.getPlazoMaximoMeses() + " meses.");
        }
    }

    /**
     * Calcula la cuota mensual fija de un crédito (sistema francés):
     * cuota = M * i / (1 - (1 + i)^-n), con i = tasa anual / 12.
     */
    public SimulacionDto simular(String codigo, long monto, int plazoMeses) {
        Producto p = obtener(codigo);
        if (p.getTipo() != TipoProducto.CREDITO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este producto no admite simulación de cuotas");
        }
        validarMonto(p, monto);
        validarPlazo(p, plazoMeses);
        double i = p.getTasaAnual().doubleValue() / 100 / 12;
        double cuota = monto * i / (1 - Math.pow(1 + i, -plazoMeses));
        long cuotaRedondeada = Math.round(cuota);
        long total = cuotaRedondeada * plazoMeses;
        BigDecimal tasaMensual = p.getTasaAnual().divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
        return new SimulacionDto(codigo, monto, plazoMeses, p.getTasaAnual(), tasaMensual,
            cuotaRedondeada, total, total - monto);
    }

    /** Ganancia de un depósito a plazo con interés simple: monto * tasa anual * meses / 12. */
    public InversionDto simularInversion(String codigo, long monto, int plazoMeses) {
        Producto p = obtener(codigo);
        if (p.getTipo() != TipoProducto.INVERSION) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Este producto no es una inversión");
        }
        validarMonto(p, monto);
        validarPlazo(p, plazoMeses);
        long ganancia = Math.round(monto * p.getTasaAnual().doubleValue() / 100 * plazoMeses / 12);
        return new InversionDto(codigo, monto, plazoMeses, p.getTasaAnual(), ganancia, monto + ganancia);
    }
}

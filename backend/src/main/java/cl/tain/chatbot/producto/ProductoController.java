package cl.tain.chatbot.producto;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/productos")
@Validated
public class ProductoController {

    private final ProductoService service;

    public ProductoController(ProductoService service) {
        this.service = service;
    }

    @GetMapping
    public List<ProductoDto> listar() {
        return service.listar().stream().map(ProductoDto::from).toList();
    }

    @GetMapping("/{codigo}")
    public ProductoDto obtener(@PathVariable String codigo) {
        return ProductoDto.from(service.obtener(codigo));
    }

    /**
     * Simula un crédito (cuota mensual) o una inversión (ganancia al vencimiento).
     * Ejemplo: GET /api/productos/credito-consumo/simulacion?monto=2000000&plazo=24
     */
    @GetMapping("/{codigo}/simulacion")
    public Object simular(@PathVariable String codigo,
                          @RequestParam @Positive long monto,
                          @RequestParam @Positive int plazo) {
        if (service.obtener(codigo).getTipo() == TipoProducto.INVERSION) {
            return service.simularInversion(codigo, monto, plazo);
        }
        return service.simular(codigo, monto, plazo);
    }
}

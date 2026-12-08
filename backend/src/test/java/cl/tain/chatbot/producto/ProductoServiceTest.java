package cl.tain.chatbot.producto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
class ProductoServiceTest {

    @Autowired
    private ProductoService service;

    @Test
    void cargaLosCuatroProductos() {
        assertThat(service.listar()).hasSize(4);
    }

    @Test
    void simulaCuotaConSistemaFrances() {
        // 1.000.000 a 12 meses con 18,5% anual -> cuota de 91.950 aprox.
        SimulacionDto s = service.simular("credito-consumo", 1_000_000, 12);
        assertThat(s.cuotaMensual()).isBetween(91_900L, 92_000L);
        assertThat(s.totalAPagar()).isEqualTo(s.cuotaMensual() * 12);
        assertThat(s.interesesTotales()).isEqualTo(s.totalAPagar() - 1_000_000);
    }

    @Test
    void rechazaMontoFueraDeRango() {
        assertThatThrownBy(() -> service.simular("credito-consumo", 100, 12))
            .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void rechazaSimularProductoQueNoEsCredito() {
        assertThatThrownBy(() -> service.simular("cuenta-vista", 1_000_000, 12))
            .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void detectaProductoPorSinonimos() {
        assertThat(service.detectar("quiero un préstamo")).get()
            .extracting(Producto::getCodigo).isEqualTo("credito-consumo");
        assertThat(service.detectar("info de la tarjeta de crédito")).get()
            .extracting(Producto::getCodigo).isEqualTo("tarjeta-credito");
        assertThat(service.detectar("hola")).isEmpty();
    }
}

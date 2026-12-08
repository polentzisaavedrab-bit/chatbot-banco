package cl.tain.chatbot.producto;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

/**
 * Carga los productos y preguntas frecuentes de {@code data.sql} solo si la base está vacía.
 * Así sirve tanto para H2 en memoria (se carga en cada inicio) como para PostgreSQL
 * en producción (se carga una sola vez y no se duplica al reiniciar).
 */
@Component
@Order(0)
public class CatalogoInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogoInicial.class);

    private final ProductoRepository productos;
    private final DataSource dataSource;

    public CatalogoInicial(ProductoRepository productos, DataSource dataSource) {
        this.productos = productos;
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (productos.count() > 0) {
            return;
        }
        ResourceDatabasePopulator populador = new ResourceDatabasePopulator(new ClassPathResource("data.sql"));
        populador.setSqlScriptEncoding("UTF-8");
        populador.execute(dataSource);
        log.info("Catálogo inicial cargado: {} productos", productos.count());
    }
}

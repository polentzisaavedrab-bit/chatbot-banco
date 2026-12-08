package cl.tain.chatbot.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea un usuario de demostración al iniciar (útil para la presentación).
 * Se desactiva con app.demo.habilitado=false; los datos están en application.properties.
 */
@Component
public class DemoDataInitializer implements ApplicationRunner {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final boolean habilitado;
    private final String rut;
    private final String password;

    public DemoDataInitializer(UsuarioRepository repository, PasswordEncoder passwordEncoder,
                               @Value("${app.demo.habilitado:true}") boolean habilitado,
                               @Value("${app.demo.rut}") String rut,
                               @Value("${app.demo.password}") String password) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.habilitado = habilitado;
        this.rut = rut;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!habilitado || repository.existsByRut(rut)) {
            return;
        }
        Usuario u = new Usuario();
        u.setRut(rut);
        u.setNombre("Cliente Demo");
        u.setEmail("demo@bancotain.cl");
        u.setPasswordHash(passwordEncoder.encode(password));
        repository.save(u);
    }
}

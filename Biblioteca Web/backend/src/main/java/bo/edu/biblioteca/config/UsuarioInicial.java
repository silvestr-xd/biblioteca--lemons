package bo.edu.biblioteca.config;
import bo.edu.biblioteca.service.InicializarDatos;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
@Configuration
public class UsuarioInicial {
    @Bean CommandLineRunner inicial(InicializarDatos datos,Environment env) {
        return args -> {
            datos.ejecutar(env.getProperty("BIBLIOTECA_INITIAL_PASSWORD"));
            datos.aplicarIntegridad();
        };
    }
}

package daw2a.gestioneventos.config;

import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dominio.Usuario;
import daw2a.gestioneventos.repo.UsuarioRepo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;

@Configuration
@Profile("dev")
public class OrganizadorDemoConfig {

    @Bean
    ApplicationRunner crearOrganizadorDemo(UsuarioRepo usuarios, PasswordEncoder encoder,
                                           @Value("${DEMO_ORGANIZADOR_PASSWORD:}") String password) {
        return args -> {
            if (password.isEmpty()) {
                return;
            }
            if (password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalArgumentException("DEMO_ORGANIZADOR_PASSWORD requiere 8 caracteres y hasta 72 bytes UTF-8");
            }
            if (!usuarios.existsByUsername("organizador-demo")) {
                usuarios.save(new Usuario("organizador-demo", "organizador-demo@example.invalid",
                        encoder.encode(password), Rol.ORGANIZADOR));
            }
        };
    }
}

package daw2a.gestioneventos.config;

import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dominio.Usuario;
import daw2a.gestioneventos.repo.UsuarioRepo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class AutenticacionConfigTest {

    @Autowired
    private UsuarioRepo usuarioRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Test
    void autenticaUsuarioNormalizadoConSuRolYRechazaCredencialesIncorrectas() {
        String password = "Clave de prueba";
        usuarioRepo.save(new Usuario("organizador01", "organizador@example.com",
                passwordEncoder.encode(password), Rol.ORGANIZADOR));

        var autenticacion = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(" ORGANIZADOR01 ", password));

        assertThat(autenticacion.isAuthenticated()).isTrue();
        assertThat(autenticacion.getName()).isEqualTo("organizador01");
        assertThat(autenticacion.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_ORGANIZADOR")
                .doesNotContain("ROLE_PARTICIPANTE");

        assertThatThrownBy(() -> authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("organizador01", "incorrecta")))
                .isInstanceOf(BadCredentialsException.class);
        assertThatThrownBy(() -> authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("inexistente", password)))
                .isInstanceOf(BadCredentialsException.class);
    }
}

package daw2a.gestioneventos.dto;

import daw2a.gestioneventos.dominio.Usuario;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;

public record RegistroRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9._-]{3,50}") String username,
        @NotBlank @Email @Size(max = 254) String email,
        @NotEmpty @Size(min = 8) String password) {

    public RegistroRequest {
        if (username != null) {
            username = Usuario.normalizarIdentificador(username);
        }
        if (email != null) {
            email = Usuario.normalizarIdentificador(email);
        }
    }

    @AssertTrue(message = "La contraseña no puede superar los 72 bytes UTF-8")
    public boolean isPasswordDentroDelLimite() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}

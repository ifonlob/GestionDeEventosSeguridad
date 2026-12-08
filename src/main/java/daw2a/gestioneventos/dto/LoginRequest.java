package daw2a.gestioneventos.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.nio.charset.StandardCharsets;

public record LoginRequest(@NotBlank String username, @NotEmpty String password) {

    @AssertTrue(message = "La contraseña no puede superar los 72 bytes UTF-8")
    public boolean isPasswordDentroDelLimite() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}

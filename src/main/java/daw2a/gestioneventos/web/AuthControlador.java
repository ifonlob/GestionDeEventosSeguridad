package daw2a.gestioneventos.web;

import daw2a.gestioneventos.config.JwtAuthenticationFilter;
import daw2a.gestioneventos.dto.ApiError;
import daw2a.gestioneventos.dto.LoginRequest;
import daw2a.gestioneventos.dto.RegistroRequest;
import daw2a.gestioneventos.dto.TokenResponse;
import daw2a.gestioneventos.dto.UsuarioResponse;
import daw2a.gestioneventos.exception.UsuarioDuplicadoException;
import daw2a.gestioneventos.servicio.AuthService;
import daw2a.gestioneventos.servicio.JwtService.TokenVerificado;
import daw2a.gestioneventos.servicio.TokensRevocados;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/auth")
public class AuthControlador {

    private final AuthService authService;
    private final TokensRevocados tokensRevocados;

    public AuthControlador(AuthService authService, TokensRevocados tokensRevocados) {
        this.authService = authService;
        this.tokensRevocados = tokensRevocados;
    }

    @PostMapping("/register")
    public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegistroRequest registro) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(registro));
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest login) {
        return authService.login(login);
    }

    @GetMapping("/me")
    public UsuarioResponse me(Principal usuario) {
        return authService.usuarioAutenticado(usuario.getName());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestAttribute(JwtAuthenticationFilter.TOKEN_VERIFICADO) TokenVerificado token) {
        tokensRevocados.revocar(token);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<ApiError> credencialesIncorrectas(HttpServletRequest request) {
        return error(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas", request);
    }

    @ExceptionHandler(UsuarioDuplicadoException.class)
    ResponseEntity<ApiError> usuarioDuplicado(UsuarioDuplicadoException ex, HttpServletRequest request) {
        return error(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<ApiError> peticionInvalida(HttpServletRequest request) {
        return error(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es válido", request);
    }

    private ResponseEntity<ApiError> error(HttpStatus estado, String mensaje, HttpServletRequest request) {
        return ResponseEntity.status(estado).body(ApiError.builder()
                .timestamp(LocalDateTime.now())
                .status(estado.value())
                .error(estado.getReasonPhrase())
                .message(mensaje)
                .path(request.getRequestURI())
                .build());
    }
}

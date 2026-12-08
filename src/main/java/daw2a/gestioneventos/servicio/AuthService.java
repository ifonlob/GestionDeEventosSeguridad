package daw2a.gestioneventos.servicio;

import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dominio.Usuario;
import daw2a.gestioneventos.dto.LoginRequest;
import daw2a.gestioneventos.dto.RegistroRequest;
import daw2a.gestioneventos.dto.TokenResponse;
import daw2a.gestioneventos.dto.UsuarioResponse;
import daw2a.gestioneventos.exception.UsuarioDuplicadoException;
import daw2a.gestioneventos.repo.UsuarioRepo;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UsuarioRepo usuarioRepo;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UsuarioRepo usuarioRepo, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService) {
        this.usuarioRepo = usuarioRepo;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public UsuarioResponse registrar(RegistroRequest registro) {
        if (existeCuenta(registro)) {
            throw new UsuarioDuplicadoException();
        }

        Usuario usuario = new Usuario(registro.username(), registro.email(),
                passwordEncoder.encode(registro.password()), Rol.PARTICIPANTE);
        Usuario guardado;
        try {
            guardado = usuarioRepo.save(usuario);
        } catch (DataIntegrityViolationException ex) {
            if (existeCuenta(registro)) {
                throw new UsuarioDuplicadoException();
            }
            throw ex;
        }

        return aRespuesta(guardado);
    }

    public TokenResponse login(LoginRequest login) {
        var credenciales = UsernamePasswordAuthenticationToken.unauthenticated(
                Usuario.normalizarIdentificador(login.username()), login.password());
        return jwtService.emitir(authenticationManager.authenticate(credenciales));
    }

    public UsuarioResponse usuarioAutenticado(String username) {
        Usuario usuario = usuarioRepo.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("Usuario no encontrado"));
        return aRespuesta(usuario);
    }

    private UsuarioResponse aRespuesta(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getUsername(),
                usuario.getEmail(), usuario.getRol());
    }

    private boolean existeCuenta(RegistroRequest registro) {
        return usuarioRepo.existsByUsername(registro.username())
                || usuarioRepo.existsByEmail(registro.email());
    }
}

package daw2a.gestioneventos.exception;

public class UsuarioDuplicadoException extends RuntimeException {
    public UsuarioDuplicadoException() {
        super("El nombre de usuario o el correo ya está registrado");
    }
}

package daw2a.gestioneventos.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}

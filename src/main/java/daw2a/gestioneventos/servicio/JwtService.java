package daw2a.gestioneventos.servicio;

import daw2a.gestioneventos.dto.TokenResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {

    private static final long DURACION_SEGUNDOS = 900;
    private final SecretKey clave;
    private final JwtParser verificador;

    public JwtService(@Value("${JWT_SECRET_BASE64:}") String secretoBase64) {
        byte[] secreto;
        try {
            secreto = Base64.getDecoder().decode(secretoBase64);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("JWT_SECRET_BASE64 debe contener una clave en Base64");
        }
        if (secreto.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET_BASE64 debe decodificar al menos 32 bytes");
        }
        clave = new SecretKeySpec(secreto, "HmacSHA256");
        verificador = Jwts.parser().verifyWith(clave).build();
    }

    public TokenResponse emitir(Authentication autenticacion) {
        Instant ahora = Instant.now();
        List<String> roles = autenticacion.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(autoridad -> autoridad.startsWith("ROLE_"))
                .map(autoridad -> autoridad.substring("ROLE_".length()))
                .toList();

        String jwt = Jwts.builder()
                .subject(autenticacion.getName())
                .claim("roles", roles)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plusSeconds(DURACION_SEGUNDOS)))
                .id(UUID.randomUUID().toString())
                .signWith(clave, Jwts.SIG.HS256)
                .compact();

        return new TokenResponse(jwt, "Bearer", DURACION_SEGUNDOS);
    }

    public TokenVerificado verificar(String jwt) {
        var firmado = verificador.parseSignedClaims(jwt);
        if (!Jwts.SIG.HS256.getId().equals(firmado.getHeader().getAlgorithm())) {
            throw new MalformedJwtException("El JWT debe estar firmado con HS256");
        }

        Claims claims = firmado.getPayload();
        String username = claims.getSubject();
        String id = claims.getId();
        Date caducidad = claims.getExpiration();

        if (username == null || username.isBlank() || id == null || id.isBlank() || caducidad == null) {
            throw new MalformedJwtException("El JWT debe incluir sub, jti y exp");
        }

        return new TokenVerificado(username, id, caducidad.toInstant());
    }

    public record TokenVerificado(String username, String jti, Instant expiraEn) {
    }
}

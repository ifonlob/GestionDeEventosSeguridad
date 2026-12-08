package daw2a.gestioneventos.servicio;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRETO = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private final JwtService jwtService = new JwtService(SECRETO);
    private final SecretKey clave = new SecretKeySpec(Base64.getDecoder().decode(SECRETO), "HmacSHA256");

    @Test
    void verificaUnTokenEmitidoPorElServicio() {
        var autenticacion = UsernamePasswordAuthenticationToken.authenticated(
                "ana01", null, List.of(new SimpleGrantedAuthority("ROLE_PARTICIPANTE")));

        var token = jwtService.verificar(jwtService.emitir(autenticacion).accessToken());

        assertThat(token.username()).isEqualTo("ana01");
        assertThat(token.jti()).isNotBlank();
        assertThat(token.expiraEn()).isAfter(Instant.now());
    }

    @Test
    void rechazaUnaFirmaHechaConOtraClave() {
        String jwt = Jwts.builder().subject("ana01").id("token-01")
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(Jwts.SIG.HS256.key().build(), Jwts.SIG.HS256).compact();

        assertThatThrownBy(() -> jwtService.verificar(jwt)).isInstanceOf(JwtException.class);
    }

    @Test
    void rechazaUnTokenCaducado() {
        String jwt = Jwts.builder().subject("ana01").id("token-01")
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(clave, Jwts.SIG.HS256).compact();

        assertThatThrownBy(() -> jwtService.verificar(jwt)).isInstanceOf(ExpiredJwtException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"sub", "jti", "exp"})
    void rechazaUnTokenSinUnClaimObligatorio(String claim) {
        String jwt = Jwts.builder().subject("ana01").id("token-01")
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .claim(claim, null)
                .signWith(clave, Jwts.SIG.HS256).compact();

        assertThatThrownBy(() -> jwtService.verificar(jwt)).isInstanceOf(MalformedJwtException.class);
    }
}

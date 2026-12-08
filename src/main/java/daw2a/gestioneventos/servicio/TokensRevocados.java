package daw2a.gestioneventos.servicio;

import daw2a.gestioneventos.servicio.JwtService.TokenVerificado;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class TokensRevocados {

    private final ConcurrentMap<String, Instant> vencimientos = new ConcurrentHashMap<>();

    public void revocar(TokenVerificado token) {
        Instant ahora = Instant.now();
        vencimientos.values().removeIf(expiraEn -> !expiraEn.isAfter(ahora));
        if (token.expiraEn().isAfter(ahora)) {
            vencimientos.put(token.jti(), token.expiraEn());
        }
    }

    public boolean estaRevocado(String jti) {
        Instant ahora = Instant.now();
        return vencimientos.computeIfPresent(jti, (id, expiraEn) ->
                expiraEn.isAfter(ahora) ? expiraEn : null) != null;
    }
}

package daw2a.gestioneventos.config;

import daw2a.gestioneventos.servicio.JwtService;
import daw2a.gestioneventos.servicio.TokensRevocados;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String TOKEN_VERIFICADO = "jwtVerificado";
    private static final String BEARER = "Bearer ";

    private final JwtService jwtService;
    private final UserDetailsService usuarios;
    private final TokensRevocados tokensRevocados;
    private final AuthenticationEntryPoint entrada;
    private final RequestMatcher rutasPublicas;

    public JwtAuthenticationFilter(JwtService jwtService, UserDetailsService usuarios,
                                   TokensRevocados tokensRevocados, AuthenticationEntryPoint entrada,
                                   RequestMatcher rutasPublicas) {
        this.jwtService = jwtService;
        this.usuarios = usuarios;
        this.tokensRevocados = tokensRevocados;
        this.entrada = entrada;
        this.rutasPublicas = rutasPublicas;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return rutasPublicas.matches(request) || CorsUtils.isPreFlightRequest(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
            try {
                var token = jwtService.verificar(header.substring(BEARER.length()));
                if (tokensRevocados.estaRevocado(token.jti())) {
                    throw new BadCredentialsException("Token revocado");
                }

                var usuario = usuarios.loadUserByUsername(token.username());
                var autenticacion = UsernamePasswordAuthenticationToken.authenticated(
                        usuario.getUsername(), null, usuario.getAuthorities());
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(autenticacion);
                SecurityContextHolder.setContext(contexto);
                request.setAttribute(TOKEN_VERIFICADO, token);
            } catch (JwtException | IllegalArgumentException | UsernameNotFoundException | BadCredentialsException ex) {
                SecurityContextHolder.clearContext();
                entrada.commence(request, response, new BadCredentialsException("Bearer no válido", ex));
                return;
            }
        }
        chain.doFilter(request, response);
    }
}

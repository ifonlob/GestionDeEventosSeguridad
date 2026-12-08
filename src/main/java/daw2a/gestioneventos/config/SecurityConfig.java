package daw2a.gestioneventos.config;

import daw2a.gestioneventos.dto.ApiError;
import daw2a.gestioneventos.servicio.JwtService;
import daw2a.gestioneventos.servicio.TokensRevocados;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService, UserDetailsService usuarios,
                                            TokensRevocados tokensRevocados, ObjectMapper objectMapper,
                                            @Value("${APP_CORS_ORIGINS:http://localhost:4200}") List<String> origenes)
            throws Exception {
        var rutas = PathPatternRequestMatcher.withDefaults();
        var rutasPublicas = new OrRequestMatcher(
                rutas.matcher(HttpMethod.POST, "/auth/register"),
                rutas.matcher(HttpMethod.POST, "/auth/login"));
        String[] rutasDominio = {"/api/v1/eventos/**", "/api/v1/organizadores/**", "/api/v1/participantes/**"};

        AuthenticationEntryPoint entrada = (request, response, ex) -> {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            escribirError(objectMapper, request, response, HttpStatus.UNAUTHORIZED,
                    "Se requiere un token Bearer válido");
        };
        var filtroJwt = new JwtAuthenticationFilter(jwtService, usuarios, tokensRevocados, entrada, rutasPublicas);

        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(origenes.stream().map(String::strip).toList());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, HttpHeaders.ACCEPT));
        cors.setAllowCredentials(false);
        var corsSource = new UrlBasedCorsConfigurationSource();
        corsSource.registerCorsConfiguration("/**", cors);

        return http
                .cors(configuracion -> configuracion.configurationSource(corsSource))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(reglas -> reglas
                        .requestMatchers(rutasPublicas).permitAll()
                        .requestMatchers(HttpMethod.GET, rutasDominio).hasAnyRole("PARTICIPANTE", "ORGANIZADOR")
                        .requestMatchers(HttpMethod.HEAD, rutasDominio).hasAnyRole("PARTICIPANTE", "ORGANIZADOR")
                        .requestMatchers(rutasDominio).hasRole("ORGANIZADOR")
                        .anyRequest().authenticated())
                .exceptionHandling(errores -> errores.authenticationEntryPoint(entrada)
                        .accessDeniedHandler((request, response, ex) ->
                                escribirError(objectMapper, request, response, HttpStatus.FORBIDDEN,
                                        "No tienes permiso para realizar esta operación")))
                .addFilterBefore(filtroJwt, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private void escribirError(ObjectMapper objectMapper, HttpServletRequest request, HttpServletResponse response,
                               HttpStatus estado, String mensaje) throws IOException {
        response.setStatus(estado.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), ApiError.builder()
                .timestamp(LocalDateTime.now())
                .status(estado.value())
                .error(estado.getReasonPhrase())
                .message(mensaje)
                .path(request.getRequestURI())
                .build());
    }
}

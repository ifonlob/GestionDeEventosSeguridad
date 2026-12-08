package daw2a.gestioneventos.web;

import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dominio.Usuario;
import daw2a.gestioneventos.repo.UsuarioRepo;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControladorTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepo usuarioRepo;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${JWT_SECRET_BASE64}")
    private String secretoBase64;

    @Test
    void registraSinPrivilegiosYElLoginEmiteUnJwtFirmado() throws Exception {
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":" Ana01 ","email":" ANA@example.com ","password":"Clave de prueba","rol":"ORGANIZADOR"}
                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("ana01"))
                .andExpect(jsonPath("$.email").value("ana@example.com"))
                .andExpect(jsonPath("$.rol").value("PARTICIPANTE"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        assertThat(passwordEncoder.matches("Clave de prueba",
                usuarioRepo.findByUsername("ana01").orElseThrow().getPasswordHash())).isTrue();

        String respuesta = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":" ANA01 ","password":"Clave de prueba"}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn().getResponse().getContentAsString();

        var clave = new SecretKeySpec(Base64.getDecoder().decode(secretoBase64), "HmacSHA256");
        Claims claims = Jwts.parser().verifyWith(clave).build()
                .parseSignedClaims(objectMapper.readTree(respuesta).get("accessToken").stringValue())
                .getPayload();
        assertThat(claims.getSubject()).isEqualTo("ana01");
        assertThat(claims.get("roles")).isEqualTo(List.of("PARTICIPANTE"));
        assertThat(claims.getId()).isNotBlank();
        assertThat(claims.getExpiration().toInstant()).isEqualTo(claims.getIssuedAt().toInstant().plusSeconds(900));
    }

    @Test
    void devuelveConflictoValidacionYCredencialesIncorrectas() throws Exception {
        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"ana01","email":"ana@example.com","password":"Clave de prueba"}
                """)).andExpect(status().isCreated());

        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":" ANA01 ","email":"otra@example.com","password":"Clave de prueba"}
                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"otra01","email":"otra@example.com","password":"%s"}
                """.formatted("€".repeat(25))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"ana01","password":"incorrecta"}
                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Credenciales incorrectas"));
    }

    @Test
    void unaEscrituraDeDominioSigueRequiriendoAutenticacion() throws Exception {
        mockMvc.perform(post("/api/v1/eventos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
    }

    @Test
    void logoutRevocaSoloElBearerPresentado() throws Exception {
        crearCuenta("ana01", Rol.PARTICIPANTE);
        String bearer = iniciarSesion("ana01");
        String otroBearer = iniciarSesion("ana01");

        mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ana01"))
                .andExpect(jsonPath("$.rol").value("PARTICIPANTE"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(post("/auth/logout").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.status").value(401));
        mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, otroBearer))
                .andExpect(status().isOk());
    }

    @Test
    void participantePuedeConsultarPeroNoEscribir() throws Exception {
        crearCuenta("ana01", Rol.PARTICIPANTE);
        String bearer = iniciarSesion("ana01");

        mockMvc.perform(get("/api/v1/eventos").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/eventos").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.path").value("/api/v1/eventos"));
        mockMvc.perform(put("/api/v1/eventos/agregar-participante/1/1").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/participantes").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/organizadores").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void organizadorPuedeCrearConsultarEditarYBorrarUnEvento() throws Exception {
        crearCuenta("organizador01", Rol.ORGANIZADOR);
        String bearer = iniciarSesion("organizador01");
        String organizador = mockMvc.perform(post("/api/v1/organizadores")
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"nombre":"Organización de prueba"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long organizadorId = objectMapper.readTree(organizador).get("id").asLong();
        String evento = """
                {"nombre":"Jornada JWT","descripcion":"Prueba del CRUD",
                "fechaInicio":"2099-12-01T10:00:00","fechaFin":"2099-12-01T12:00:00","organizadorId":%d}
                """.formatted(organizadorId);

        String creado = mockMvc.perform(post("/api/v1/eventos").header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(evento))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long eventoId = objectMapper.readTree(creado).get("id").asLong();
        mockMvc.perform(get("/api/v1/eventos/id/{id}", eventoId).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Jornada JWT"));
        mockMvc.perform(put("/api/v1/eventos/{id}", eventoId).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(evento.replace("Jornada JWT", "Jornada editada")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Jornada editada"));
        mockMvc.perform(delete("/api/v1/eventos/{id}", eventoId).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/eventos/id/{id}", eventoId).header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNotFound());
    }

    @Test
    void rechazaBearersInvalidosEnRutasProtegidasSinBloquearElLogin() throws Exception {
        crearCuenta("ana01", Rol.PARTICIPANTE);
        var clave = new SecretKeySpec(Base64.getDecoder().decode(secretoBase64), "HmacSHA256");
        String caducado = Jwts.builder().subject("ana01").id("caducado")
                .expiration(Date.from(Instant.now().minusSeconds(60))).signWith(clave, Jwts.SIG.HS256).compact();
        String otraFirma = Jwts.builder().subject("ana01").id("otra-firma")
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(Jwts.SIG.HS256.key().build(), Jwts.SIG.HS256).compact();

        for (String token : List.of(caducado, otraFirma, "no-es-un-jwt")) {
            mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));
        }
        mockMvc.perform(post("/auth/login").header(HttpHeaders.AUTHORIZATION, "Bearer " + caducado)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"username":"ana01","password":"Clave de prueba"}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void corsPermiteElPreflightDeAngularSinTokenYRechazaOtrosOrigenes() throws Exception {
        mockMvc.perform(options("/api/v1/eventos")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, "authorization, content-type"));

        mockMvc.perform(options("/api/v1/eventos")
                        .header(HttpHeaders.ORIGIN, "https://otro.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    private void crearCuenta(String username, Rol rol) {
        usuarioRepo.save(new Usuario(username, username + "@example.com",
                passwordEncoder.encode("Clave de prueba"), rol));
    }

    private String iniciarSesion(String username) throws Exception {
        String respuesta = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"username":"%s","password":"Clave de prueba"}
                """.formatted(username)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + objectMapper.readTree(respuesta).get("accessToken").stringValue();
    }
}

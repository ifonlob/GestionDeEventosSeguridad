package daw2a.gestioneventos.web;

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
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
    }
}

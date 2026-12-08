package daw2a.gestioneventos;

import daw2a.gestioneventos.dominio.Evento;
import daw2a.gestioneventos.dominio.Organizador;
import daw2a.gestioneventos.dominio.Participante;
import daw2a.gestioneventos.repo.EventoRepo;
import daw2a.gestioneventos.repo.OrganizadorRepo;
import daw2a.gestioneventos.repo.ParticipanteRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;

@EnabledIfEnvironmentVariable(named = "POSTGRES_TEST_URL", matches = ".+")
@SpringBootTest
@ActiveProfiles("prod")
@Transactional
class PostgresJpaTest {
    private static final String SCHEMA = "jpa_" + UUID.randomUUID().toString().replace("-", "");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> System.getenv("POSTGRES_TEST_URL"));
        registry.add("spring.datasource.username", () -> System.getenv("POSTGRES_TEST_USER"));
        registry.add("spring.datasource.password", () -> System.getenv("POSTGRES_TEST_PASSWORD"));
        registry.add("spring.flyway.schemas", () -> SCHEMA);
        registry.add("spring.flyway.default-schema", () -> SCHEMA);
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> SCHEMA);
    }

    @Autowired OrganizadorRepo organizadores;
    @Autowired EventoRepo eventos;
    @Autowired ParticipanteRepo participantes;

    @Test
    void validaMapeoYGuardaRelacionesConEsquemaMigrado() {
        var organizador = organizadores.saveAndFlush(Organizador.builder().nombre("Organizador PostgreSQL").build());
        var evento = eventos.saveAndFlush(Evento.builder().nombre("Evento PostgreSQL").descripcion("x".repeat(500)).organizador(organizador).build());
        var participante = participantes.saveAndFlush(Participante.builder().nombre("Ana").usuario("ana001").contrasenia("hash").evento(evento).build());
        assertEquals(evento.getId(), participantes.findById(participante.getId()).orElseThrow().getEvento().getId());
    }
}

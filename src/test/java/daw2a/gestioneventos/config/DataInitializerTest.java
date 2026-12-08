package daw2a.gestioneventos.config;

import daw2a.gestioneventos.repo.EventoRepo;
import daw2a.gestioneventos.repo.OrganizadorRepo;
import daw2a.gestioneventos.repo.ParticipanteRepo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {"seed.organizadores=8", "seed.eventos=16", "seed.participantes=40"})
@ActiveProfiles("dev")
class DataInitializerTest {

    @Autowired private OrganizadorRepo organizadorRepo;
    @Autowired private EventoRepo eventoRepo;
    @Autowired private ParticipanteRepo participanteRepo;

    @Test
    void generaDatosValidosConLasCantidadesConfiguradas() {
        assertEquals(8, organizadorRepo.count());
        assertEquals(16, eventoRepo.count());
        assertEquals(40, participanteRepo.count());
        assertTrue(participanteRepo.findAll().stream()
                .allMatch(p -> p.getUsuario().length() >= 6 && p.getUsuario().length() <= 15));
    }
}

package daw2a.gestioneventos;

import daw2a.gestioneventos.dominio.Evento;
import daw2a.gestioneventos.dominio.Organizador;
import daw2a.gestioneventos.dominio.Participante;
import daw2a.gestioneventos.exception.RecursoNoEncontradoException;
import daw2a.gestioneventos.exception.EventoNoEncontradoException;
import daw2a.gestioneventos.dto.EventoRequestDTO;
import daw2a.gestioneventos.repo.EventoRepo;
import daw2a.gestioneventos.repo.OrganizadorRepo;
import daw2a.gestioneventos.repo.ParticipanteRepo;
import daw2a.gestioneventos.servicio.EventoServicio;
import daw2a.gestioneventos.servicio.ParticipanteServicio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:asociacion;DB_CLOSE_DELAY=-1", "seed.organizadores=0", "seed.eventos=0", "seed.participantes=0"})
@ActiveProfiles("dev")
@Transactional
class EventoPersistenciaTest {
    @Autowired OrganizadorRepo organizadores;
    @Autowired EventoRepo eventos;
    @Autowired ParticipanteRepo participantes;
    @Autowired EventoServicio servicio;
    @Autowired ParticipanteServicio participanteServicio;

    @Test
    void asociaParticipanteSinDuplicadosYProtegeContrasena() {
        var org = organizadores.save(Organizador.builder().nombre("Organizador").build());
        var primero = eventos.save(Evento.builder().nombre("Primero").descripcion("Descripción").organizador(org).build());
        var segundo = eventos.save(Evento.builder().nombre("Segundo").descripcion("Descripción").organizador(org).build());
        var participante = participanteServicio.crearParticipante(Participante.builder().nombre("Ana")
                .usuario("usuario01").contrasenia("secreto").evento(primero).build());
        assertTrue(new BCryptPasswordEncoder().matches("secreto", participante.getContrasenia()));
        assertEquals(segundo.getId(), servicio.agregarParticipante(segundo.getId(), participante.getId()).getId());
        servicio.agregarParticipante(segundo.getId(), participante.getId());
        participantes.flush();
        assertEquals(segundo.getId(), participantes.findById(participante.getId()).orElseThrow().getEvento().getId());
        assertEquals(1, participantes.count());
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.agregarParticipante(segundo.getId(), 999999L));
        assertThrows(EventoNoEncontradoException.class, () -> servicio.agregarParticipante(999999L, participante.getId()));
    }

    @Test
    void edicionParcialConservaOrganizadorYRechazaFechasIncoherentes() {
        var org = organizadores.save(Organizador.builder().nombre("Organizador parcial").build());
        var inicio = java.time.LocalDateTime.now().plusDays(2);
        var evento = eventos.save(Evento.builder().nombre("Evento parcial").descripcion("Antes")
                .fechaInicio(inicio).fechaFin(inicio.plusHours(2)).organizador(org).build());
        var cambios = new EventoRequestDTO();
        cambios.setDescripcion("Después");
        assertEquals(org.getId(), servicio.actualizarEvento(evento.getId(), cambios).getOrganizadorId());
        assertEquals("Después", eventos.findById(evento.getId()).orElseThrow().getDescripcion());
        var invalido = new EventoRequestDTO();
        invalido.setFechaFin(inicio.minusHours(1));
        assertThrows(IllegalArgumentException.class, () -> servicio.actualizarEvento(evento.getId(), invalido));
    }
}

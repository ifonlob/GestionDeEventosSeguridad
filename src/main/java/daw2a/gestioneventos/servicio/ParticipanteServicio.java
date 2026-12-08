package daw2a.gestioneventos.servicio;

import daw2a.gestioneventos.dominio.Participante;
import daw2a.gestioneventos.repo.ParticipanteRepo;
import daw2a.gestioneventos.repo.EventoRepo;
import daw2a.gestioneventos.exception.EventoNoEncontradoException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ParticipanteServicio {
    private final ParticipanteRepo participanteRepo;
    private final EventoRepo eventoRepo;

    public ParticipanteServicio(ParticipanteRepo participanteRepo, EventoRepo eventoRepo) {
        this.participanteRepo = participanteRepo;
        this.eventoRepo = eventoRepo;
    }

    public List<Participante> listarParticipantes(){
        return participanteRepo.findAll();
    }

    public Participante obtenerPorId(Long id){
        return participanteRepo.findById(id).orElse(null);
    }

    public Participante crearParticipante(Participante participante){
        if (participante.getContrasenia().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("La contraseña es demasiado larga");
        }
        Long eventoId = participante.getEvento().getId();
        participante.setEvento(eventoRepo.findById(eventoId).orElseThrow(() -> new EventoNoEncontradoException(eventoId)));
        participante.setContrasenia(new BCryptPasswordEncoder().encode(participante.getContrasenia()));
        return participanteRepo.save(participante);
    }
}


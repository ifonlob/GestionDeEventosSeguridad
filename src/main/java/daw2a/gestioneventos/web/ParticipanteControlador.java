package daw2a.gestioneventos.web;

import daw2a.gestioneventos.dominio.Participante;
import daw2a.gestioneventos.dominio.Evento;
import daw2a.gestioneventos.dto.ParticipanteRequest;
import daw2a.gestioneventos.dto.ParticipanteResponse;
import jakarta.validation.Valid;
import daw2a.gestioneventos.servicio.ParticipanteServicio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/participantes")
public class ParticipanteControlador {

    private final ParticipanteServicio participanteServicio;

    public ParticipanteControlador(ParticipanteServicio participanteServicio) {
        this.participanteServicio = participanteServicio;
    }

    @GetMapping
    public ResponseEntity<List<ParticipanteResponse>> listar() {
        // TODO: implementar lógica real de listado de participantes
        List<Participante> participantes = participanteServicio.listarParticipantes();
        return ResponseEntity.ok(participantes.stream().map(ParticipanteResponse::from).toList());
    }

    @PostMapping
    public ResponseEntity<ParticipanteResponse> crear(@Valid @RequestBody ParticipanteRequest request) {
        // TODO: implementar lógica real de creación (validaciones, etc.)
        Participante participante = Participante.builder().nombre(request.nombre()).usuario(request.usuario())
                .contrasenia(request.contrasenia()).evento(Evento.builder().id(request.idEvento()).build()).build();
        Participante creado = participanteServicio.crearParticipante(participante);
        return ResponseEntity.status(HttpStatus.CREATED).body(ParticipanteResponse.from(creado));
    }
}

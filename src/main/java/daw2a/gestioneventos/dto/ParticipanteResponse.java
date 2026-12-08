package daw2a.gestioneventos.dto;

import daw2a.gestioneventos.dominio.Participante;

public record ParticipanteResponse(Long id, String nombre, String usuario) {
    public static ParticipanteResponse from(Participante participante) {
        return new ParticipanteResponse(participante.getId(), participante.getNombre(), participante.getUsuario());
    }
}

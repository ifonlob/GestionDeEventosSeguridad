package daw2a.gestioneventos.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ParticipanteRequest(
        @NotBlank @Size(max = 255) String nombre,
        @NotBlank @Size(min = 6, max = 15) String usuario,
        @NotBlank String contrasenia,
        Long eventoId,
        @Valid EventoReferencia evento) {
    public record EventoReferencia(@NotNull Long id) {}

    @AssertTrue(message = "Debe indicarse un único evento válido")
    public boolean isEventoValido() {
        return (eventoId != null || evento != null && evento.id() != null)
                && (eventoId == null || evento == null || eventoId.equals(evento.id()));
    }

    public Long idEvento() {
        return eventoId != null ? eventoId : evento.id();
    }
}

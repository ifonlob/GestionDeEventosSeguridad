package daw2a.gestioneventos.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.groups.Default;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
// DTO (de entrada) para la creación o actualización de un evento
public class EventoRequestDTO {
    public interface Creacion extends Default {}

    @NotBlank(message = "El nombre es obligatorio", groups = Creacion.class)
    @Size(max = 255)
    private String nombre;

    @NotBlank(message = "La descripción es obligatoria", groups = Creacion.class)
    @Size(max = 500, message = "La descripción no puede superar los 500 caracteres")
    private String descripcion;

    @FutureOrPresent(message = "La fecha no puede ser anterior a hoy")
    @NotNull(groups = Creacion.class)
    private LocalDateTime fechaInicio;

    @FutureOrPresent(message = "La fecha debe ser igual o posterior a la fecha de inicio")
    @NotNull(groups = Creacion.class)
    private LocalDateTime fechaFin;

    @NotNull(groups = Creacion.class)
    private Long organizadorId;
}

package daw2a.gestioneventos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OrganizadorRequest(@NotBlank @Size(max = 255) String nombre) {}

package daw2a.gestioneventos.dto;

import daw2a.gestioneventos.dominio.Organizador;

public record OrganizadorResponse(Long id, String nombre) {
    public static OrganizadorResponse from(Organizador organizador) {
        return new OrganizadorResponse(organizador.getId(), organizador.getNombre());
    }
}

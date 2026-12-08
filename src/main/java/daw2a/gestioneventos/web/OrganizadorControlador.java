package daw2a.gestioneventos.web;

import daw2a.gestioneventos.dominio.Organizador;
import daw2a.gestioneventos.dto.OrganizadorRequest;
import daw2a.gestioneventos.dto.OrganizadorResponse;
import jakarta.validation.Valid;
import daw2a.gestioneventos.servicio.OrganizadorServicio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequestMapping("/api/v1/organizadores")
@RestController
public class OrganizadorControlador {

    private final OrganizadorServicio organizadorServicio;

    public OrganizadorControlador(OrganizadorServicio organizadorServicio) {
        this.organizadorServicio = organizadorServicio;
    }

    @GetMapping
    public ResponseEntity<List<OrganizadorResponse>> listar() {
        // TODO: implementar lógica real de listado de organizadores
        List<Organizador> organizadores = organizadorServicio.listarOrganizadores();
        return ResponseEntity.ok(organizadores.stream().map(OrganizadorResponse::from).toList());
    }

    @PostMapping
    public ResponseEntity<OrganizadorResponse> crear(@Valid @RequestBody OrganizadorRequest request) {
        // TODO: implementar lógica real de creación (validaciones, etc.)
        Organizador creado = organizadorServicio.crearOrganizador(Organizador.builder().nombre(request.nombre()).build());
        return ResponseEntity.status(HttpStatus.CREATED).body(OrganizadorResponse.from(creado));
    }
}

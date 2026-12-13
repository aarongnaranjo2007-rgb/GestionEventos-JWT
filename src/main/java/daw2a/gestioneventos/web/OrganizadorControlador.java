package daw2a.gestioneventos.web;

import daw2a.gestioneventos.dominio.Organizador;
import daw2a.gestioneventos.dto.OrganizadorDtos.Respuesta;
import daw2a.gestioneventos.dto.OrganizadorDtos.Solicitud;
import daw2a.gestioneventos.servicio.OrganizadorServicio;
import jakarta.validation.Valid;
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
    public ResponseEntity<List<Respuesta>> listar() {
        return ResponseEntity.ok(organizadorServicio.listarOrganizadores().stream().map(Respuesta::new).toList());
    }

    @PostMapping
    public ResponseEntity<Respuesta> crear(@Valid @RequestBody Solicitud solicitud) {
        Organizador organizador = Organizador.builder().nombre(solicitud.nombre()).build();
        Organizador creado = organizadorServicio.crearOrganizador(organizador);
        return ResponseEntity.status(HttpStatus.CREATED).body(new Respuesta(creado));
    }
}

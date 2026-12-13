package daw2a.gestioneventos.web;

import daw2a.gestioneventos.dominio.Participante;
import daw2a.gestioneventos.dto.ParticipanteDtos.Respuesta;
import daw2a.gestioneventos.dto.ParticipanteDtos.Solicitud;
import daw2a.gestioneventos.servicio.ParticipanteServicio;
import jakarta.validation.Valid;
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
    public ResponseEntity<List<Respuesta>> listar() {
        return ResponseEntity.ok(participanteServicio.listarParticipantes().stream().map(Respuesta::new).toList());
    }

    @PostMapping
    public ResponseEntity<Respuesta> crear(@Valid @RequestBody Solicitud solicitud) {
        Participante creado = participanteServicio.crearParticipante(solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(new Respuesta(creado));
    }
}

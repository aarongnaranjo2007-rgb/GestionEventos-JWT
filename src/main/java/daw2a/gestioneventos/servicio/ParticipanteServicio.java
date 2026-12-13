package daw2a.gestioneventos.servicio;

import daw2a.gestioneventos.dominio.Participante;
import daw2a.gestioneventos.dto.ParticipanteDtos.Solicitud;
import daw2a.gestioneventos.exception.EventoNoEncontradoException;
import daw2a.gestioneventos.repo.EventoRepo;
import daw2a.gestioneventos.repo.ParticipanteRepo;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class ParticipanteServicio {
    private final ParticipanteRepo participanteRepo;
    private final EventoRepo eventoRepo;
    private final PasswordEncoder passwords;

    public ParticipanteServicio(ParticipanteRepo participanteRepo, EventoRepo eventoRepo, PasswordEncoder passwords) {
        this.participanteRepo = participanteRepo;
        this.eventoRepo = eventoRepo;
        this.passwords = passwords;
    }

    public List<Participante> listarParticipantes(){
        return participanteRepo.findAll();
    }

    public Participante obtenerPorId(Long id){
        return participanteRepo.findById(id).orElse(null);
    }

    public Participante crearParticipante(Solicitud solicitud) {
        if (solicitud.contrasenia().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña excede 72 bytes");
        }
        var evento = eventoRepo.findById(solicitud.eventoId())
                .orElseThrow(() -> new EventoNoEncontradoException(solicitud.eventoId()));
        return participanteRepo.save(Participante.builder()
                .nombre(solicitud.nombre()).usuario(solicitud.usuario())
                .contrasenia(passwords.encode(solicitud.contrasenia())).evento(evento).build());
    }
}


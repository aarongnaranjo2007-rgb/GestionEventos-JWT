package daw2a.gestioneventos.dto;

import daw2a.gestioneventos.dominio.Participante;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class ParticipanteDtos {
    private ParticipanteDtos() {
    }

    public record Solicitud(
            @NotBlank @Size(max = 255) String nombre,
            @NotBlank @Size(min = 6, max = 15) String usuario,
            @NotBlank @Size(max = 72) String contrasenia,
            @NotNull @Positive Long eventoId) {
    }

    public record Respuesta(Long id, String nombre, String usuario) {
        public Respuesta(Participante participante) {
            this(participante.getId(), participante.getNombre(), participante.getUsuario());
        }
    }
}

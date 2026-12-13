package daw2a.gestioneventos.dto;

import daw2a.gestioneventos.dominio.Organizador;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class OrganizadorDtos {
    private OrganizadorDtos() {
    }

    public record Solicitud(@NotBlank @Size(max = 255) String nombre) {
    }

    public record Respuesta(Long id, String nombre) {
        public Respuesta(Organizador organizador) {
            this(organizador.getId(), organizador.getNombre());
        }
    }
}

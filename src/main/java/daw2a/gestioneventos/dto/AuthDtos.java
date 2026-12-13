package daw2a.gestioneventos.dto;

import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dominio.Usuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record Registro(
            @NotBlank @Size(max = 255) @Pattern(regexp = "\\S+") String username,
            @NotBlank @Size(min = 8, max = 72) String password) {
    }

    public record Login(
            @NotBlank @Size(max = 255) String username,
            @NotBlank @Size(max = 72) String password) {
    }

    public record UsuarioDto(Long id, String username, Rol rol) {
        public UsuarioDto(Usuario usuario) {
            this(usuario.getId(), usuario.getUsername(), usuario.getRol());
        }
    }

    public record Token(String token) {
    }
}

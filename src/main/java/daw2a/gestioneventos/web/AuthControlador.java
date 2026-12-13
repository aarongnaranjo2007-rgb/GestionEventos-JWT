package daw2a.gestioneventos.web;

import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dominio.Usuario;
import daw2a.gestioneventos.dto.AuthDtos.Login;
import daw2a.gestioneventos.dto.AuthDtos.Registro;
import daw2a.gestioneventos.dto.AuthDtos.Token;
import daw2a.gestioneventos.dto.AuthDtos.UsuarioDto;
import daw2a.gestioneventos.repo.UsuarioRepo;
import daw2a.gestioneventos.seguridad.JwtServicio;
import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
public class AuthControlador {
    private final UsuarioRepo usuarios;
    private final PasswordEncoder passwords;
    private final JwtServicio jwt;
    private final String hashSinUsuario;

    public AuthControlador(UsuarioRepo usuarios, PasswordEncoder passwords, JwtServicio jwt) {
        this.usuarios = usuarios;
        this.passwords = passwords;
        this.jwt = jwt;
        this.hashSinUsuario = passwords.encode(UUID.randomUUID().toString());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto register(@Valid @RequestBody Registro registro) {
        if (longitudPassword(registro.password()) > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña excede 72 bytes");
        }

        try {
            var usuario = new Usuario(registro.username(), passwords.encode(registro.password()), Rol.PARTICIPANTE);
            return new UsuarioDto(usuarios.save(usuario));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El usuario ya existe");
        }
    }

    @PostMapping("/login")
    public Token login(@Valid @RequestBody Login login) {
        if (longitudPassword(login.password()) > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña excede 72 bytes");
        }
        var usuario = usuarios.findByUsername(login.username());
        String hash = usuario.map(Usuario::getPasswordHash).orElse(hashSinUsuario);
        if (!passwords.matches(login.password(), hash) || usuario.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas");
        }
        return new Token(jwt.emitir(usuario.get()));
    }

    @GetMapping("/me")
    public UsuarioDto me(Authentication authentication) {
        return usuarios.findByUsername(authentication.getName())
                .map(UsuarioDto::new)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario desconocido"));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(Authentication authentication) {
        jwt.revocar((Claims) authentication.getDetails());
    }

    private int longitudPassword(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length;
    }
}

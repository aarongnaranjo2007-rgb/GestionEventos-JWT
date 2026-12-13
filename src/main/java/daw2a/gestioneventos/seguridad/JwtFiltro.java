package daw2a.gestioneventos.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class JwtFiltro extends OncePerRequestFilter {
    private final JwtServicio jwt;
    private final UserDetailsService usuarios;

    public JwtFiltro(JwtServicio jwt, UserDetailsService usuarios) {
        this.jwt = jwt;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String cabecera = request.getHeader("Authorization");
        if (cabecera != null && cabecera.regionMatches(true, 0, "Bearer ", 0, 7)) {
            try {
                Claims claims = jwt.validar(cabecera.substring(7));
                var usuario = usuarios.loadUserByUsername(claims.getSubject());
                var autenticacion = UsernamePasswordAuthenticationToken.authenticated(
                        usuario, null, usuario.getAuthorities());
                autenticacion.setDetails(claims);
                var contexto = SecurityContextHolder.createEmptyContext();
                contexto.setAuthentication(autenticacion);
                SecurityContextHolder.setContext(contexto);
            } catch (JwtException | IllegalArgumentException | UsernameNotFoundException ex) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}

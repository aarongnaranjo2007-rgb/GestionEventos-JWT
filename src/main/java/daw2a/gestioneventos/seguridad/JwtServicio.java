package daw2a.gestioneventos.seguridad;

import daw2a.gestioneventos.dominio.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Service
public class JwtServicio {
    private final SecretKey key;
    private final JwtParser parser;
    private final ConcurrentMap<String, Instant> revocados = new ConcurrentHashMap<>();

    public JwtServicio(@Value("${app.jwt.secret:}") String secret,
                       @Value("${app.jwt.require-secret:false}") boolean claveObligatoria) {
        if (claveObligatoria && secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET es obligatoria en producción");
        }
        key = secret.isBlank() ? Jwts.SIG.HS256.key().build()
                : Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        parser = Jwts.parser().verifyWith(key).build();
    }

    public String emitir(Usuario usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(usuario.getUsername())
                .claim("roles", List.of(usuario.getRol().name()))
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plusSeconds(900)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public Claims validar(String token) {
        Claims claims = parser.parseSignedClaims(token).getPayload();
        if (claims.getSubject() == null || claims.getSubject().isBlank()
                || claims.getExpiration() == null || claims.getId() == null
                || claims.getId().isBlank() || revocados.containsKey(claims.getId())) {
            throw new JwtException("Token inválido o revocado");
        }
        return claims;
    }

    public void revocar(Claims claims) {
        Instant ahora = Instant.now();
        revocados.values().removeIf(expira -> !expira.isAfter(ahora));
        revocados.put(claims.getId(), claims.getExpiration().toInstant());
    }
}

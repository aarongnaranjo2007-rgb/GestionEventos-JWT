package daw2a.gestioneventos.config;

import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dominio.Usuario;
import daw2a.gestioneventos.exception.ApiExceptionHandler;
import daw2a.gestioneventos.repo.UsuarioRepo;
import daw2a.gestioneventos.seguridad.JwtFiltro;
import daw2a.gestioneventos.seguridad.JwtServicio;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
public class SeguridadConfig {
    private static final String[] GESTION = {
            "/api/v1/eventos", "/api/v1/eventos/**",
            "/api/v1/organizadores", "/api/v1/organizadores/**"
    };

    @Bean
    SecurityFilterChain seguridad(HttpSecurity http, JwtServicio jwt, UserDetailsService usuarios,
                                  ObjectMapper mapper, @Value("${app.cors.origin:http://localhost:4200}") String origen)
            throws Exception {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(origen));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        var corsSource = new UrlBasedCorsConfigurationSource();
        corsSource.registerCorsConfiguration("/**", cors);

        return http
                .cors(c -> c.configurationSource(corsSource))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/register", "/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api-docs/gestioneventos-v1.yaml").permitAll()
                        .requestMatchers(HttpMethod.POST, GESTION).hasRole("ORGANIZADOR")
                        .requestMatchers(HttpMethod.PUT, GESTION).hasRole("ORGANIZADOR")
                        .requestMatchers(HttpMethod.PATCH, GESTION).hasRole("ORGANIZADOR")
                        .requestMatchers(HttpMethod.DELETE, GESTION).hasRole("ORGANIZADOR")
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((req, res, ex) -> {
                            res.setStatus(HttpStatus.UNAUTHORIZED.value());
                            res.setHeader("WWW-Authenticate", "Bearer");
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            mapper.writeValue(res.getOutputStream(), ApiExceptionHandler.error(
                                    HttpStatus.UNAUTHORIZED, "Se requiere un token válido", req));
                        })
                        .accessDeniedHandler((req, res, ex) -> {
                            res.setStatus(HttpStatus.FORBIDDEN.value());
                            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            mapper.writeValue(res.getOutputStream(), ApiExceptionHandler.error(
                                    HttpStatus.FORBIDDEN, "Tu rol no permite esta operación", req));
                        }))
                .addFilterBefore(new JwtFiltro(jwt, usuarios), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UsuarioRepo usuarios) {
        return username -> usuarios.findByUsername(username)
                .map(usuario -> User.withUsername(usuario.getUsername())
                        .password(usuario.getPasswordHash())
                        .roles(usuario.getRol().name())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Usuario desconocido"));
    }

    @Bean
    @Profile("dev")
    ApplicationRunner organizadorLocal(UsuarioRepo usuarios, PasswordEncoder passwords,
                                       @Value("${DEV_ORGANIZADOR_PASSWORD:}") String password) {
        return args -> {
            if (password.isBlank()) {
                return;
            }
            if (password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalArgumentException("DEV_ORGANIZADOR_PASSWORD requiere entre 8 caracteres y 72 bytes");
            }
            if (usuarios.findByUsername("organizador-local").isEmpty()) {
                usuarios.save(new Usuario("organizador-local", passwords.encode(password), Rol.ORGANIZADOR));
            }
        };
    }
}

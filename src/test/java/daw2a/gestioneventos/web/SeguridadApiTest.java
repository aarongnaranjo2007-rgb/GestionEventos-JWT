package daw2a.gestioneventos.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dominio.Usuario;
import daw2a.gestioneventos.repo.UsuarioRepo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SeguridadApiTest {
    private static final String PASSWORD = "clave-de-prueba";
    private static final String EVENTOS = "/api/v1/eventos";
    private final ObjectMapper json = new ObjectMapper();

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepo usuarios;
    @Autowired private PasswordEncoder passwords;

    @Test
    void registroLoginMeYRevocacion() throws Exception {
        String username = participante();

        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credenciales(username, "clave-incorrecta")))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(credenciales(username, PASSWORD)))
                .andExpect(status().isConflict());

        String bearer = login(username);
        mvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.rol").value("PARTICIPANTE"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(post("/auth/logout").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isNoContent());
        mvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void crudDeEventosRespetaLosRolesYElContrato() throws Exception {
        String participante = login(participante());
        String administrador = "organizador-" + UUID.randomUUID();
        usuarios.save(new Usuario(administrador, passwords.encode(PASSWORD), Rol.ORGANIZADOR));
        String organizador = login(administrador);

        long organizadorId = cuerpo(mvc.perform(post("/api/v1/organizadores")
                        .header(HttpHeaders.AUTHORIZATION, organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("nombre", administrador))))
                        .andExpect(status().isCreated())).get("id").asLong();
        String nombre = "Evento " + UUID.randomUUID();
        String datos = json.writeValueAsString(Map.of("nombre", nombre, "organizadorId", organizadorId));

        mvc.perform(get(EVENTOS).header(HttpHeaders.AUTHORIZATION, participante))
                .andExpect(status().isOk());
        mvc.perform(get(EVENTOS).header(HttpHeaders.AUTHORIZATION, "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());

        JsonNode contrato;
        try (var stream = getClass().getResourceAsStream("/static/api-docs/gestioneventos-v1.yaml")) {
            assertThat(stream).isNotNull();
            contrato = json.valueToTree(new Yaml(new SafeConstructor(new LoaderOptions())).load(stream));
        }
        var error = mvc.perform(post(EVENTOS).header(HttpHeaders.AUTHORIZATION, participante)
                .contentType(MediaType.APPLICATION_JSON).content(datos)).andExpect(status().isForbidden());
        assertThat(verificarContrato(contrato, error).get("status").asInt()).isEqualTo(403);

        var creado = mvc.perform(post(EVENTOS).header(HttpHeaders.AUTHORIZATION, organizador)
                .contentType(MediaType.APPLICATION_JSON).content(datos)).andExpect(status().isCreated());
        var evento = verificarContrato(contrato, creado);
        long id = evento.get("id").asLong();
        assertThat(evento.get("nombre").asText()).isEqualTo(nombre);

        mvc.perform(get(EVENTOS + "/id/{id}", id).header(HttpHeaders.AUTHORIZATION, organizador))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        mvc.perform(put(EVENTOS + "/{id}", id).header(HttpHeaders.AUTHORIZATION, organizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("nombre", nombre + " editado", "organizadorId", organizadorId))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value(nombre + " editado"));
        mvc.perform(delete(EVENTOS + "/{id}", id).header(HttpHeaders.AUTHORIZATION, organizador))
                .andExpect(status().isNoContent());
        mvc.perform(get(EVENTOS + "/id/{id}", id).header(HttpHeaders.AUTHORIZATION, organizador))
                .andExpect(status().isNotFound());
    }

    @Test
    void angularPuedeCompletarElPreflight() throws Exception {
        mvc.perform(options(EVENTOS)
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization, Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
    }

    private String participante() throws Exception {
        String username = "participante-" + UUID.randomUUID();
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(credenciales(username, PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("PARTICIPANTE"))
                .andExpect(jsonPath("$.password").doesNotExist());
        var hash = usuarios.findByUsername(username).orElseThrow().getPasswordHash();
        assertThat(hash).isNotEqualTo(PASSWORD);
        assertThat(passwords.matches(PASSWORD, hash)).isTrue();
        return username;
    }

    private String login(String username) throws Exception {
        var respuesta = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credenciales(username, PASSWORD)))
                .andExpect(status().isOk());
        return "Bearer " + cuerpo(respuesta).get("token").asText();
    }

    private String credenciales(String username, String password) throws Exception {
        return json.writeValueAsString(Map.of("username", username, "password", password));
    }

    private JsonNode cuerpo(ResultActions resultado) throws Exception {
        return json.readTree(resultado.andReturn().getResponse().getContentAsByteArray());
    }

    private JsonNode verificarContrato(JsonNode contrato, ResultActions resultado) throws Exception {
        var respuesta = resultado.andReturn().getResponse();
        var operacion = contrato.path("paths").path(EVENTOS).path("post");
        assertThat(contrato.path("security").get(0).has("bearerAuth")).isTrue();
        var especificacion = resolverReferencia(contrato,
                operacion.path("responses").path(Integer.toString(respuesta.getStatus())));
        var esquema = resolverReferencia(contrato, especificacion.path("content").path("application/json").path("schema"));
        assertThat(esquema.path("required").isArray()).isTrue();
        assertThat(respuesta.getContentType()).startsWith(MediaType.APPLICATION_JSON_VALUE);
        var datos = cuerpo(resultado);
        for (var obligatorio : esquema.path("required")) {
            String nombre = obligatorio.asText();
            assertThat(datos.has(nombre)).as("campo OpenAPI %s", nombre).isTrue();
            if (!datos.get(nombre).isNull()) {
                var tipo = esquema.path("properties").path(nombre).path("type");
                if (tipo.isTextual()) {
                    assertThat(datos.get(nombre).isIntegralNumber()).as("tipo de %s", nombre)
                            .isEqualTo("integer".equals(tipo.asText()));
                    if ("string".equals(tipo.asText())) {
                        assertThat(datos.get(nombre).isTextual()).as("tipo de %s", nombre).isTrue();
                    }
                }
            }
        }
        return datos;
    }

    private JsonNode resolverReferencia(JsonNode documento, JsonNode nodo) {
        return nodo.has("$ref") ? documento.at(nodo.get("$ref").asText().substring(1)) : nodo;
    }
}

package daw2a.gestioneventos;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.DriverManager;

import static org.assertj.core.api.Assertions.assertThat;

class MigracionesTest {
    @TempDir Path temporal;

    @Test
    void aplicaAmbasMigracionesDesdeCero() {
        var flyway = Flyway.configure().dataSource(url("limpia"), "sa", "").load();
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(2);
        assertThat(flyway.info().current().getVersion()).isEqualTo(MigrationVersion.fromVersion("2"));
    }

    @Test
    void conservaUnEventoAlActualizarDeV1AV2() throws Exception {
        String url = url("actualizacion");
        Flyway.configure().dataSource(url, "sa", "").target(MigrationVersion.fromVersion("1")).load().migrate();
        try (var conexion = DriverManager.getConnection(url, "sa", ""); var sql = conexion.createStatement()) {
            sql.executeUpdate("INSERT INTO evento (id, nombre, descripcion, tipo) "
                    + "VALUES (25, 'Evento anterior', 'Dato conservado', 'CONGRESO')");
        }
        var actualizada = Flyway.configure().dataSource(url, "sa", "").load();
        assertThat(actualizada.migrate().migrationsExecuted).isEqualTo(1);
        try (var conexion = DriverManager.getConnection(url, "sa", "");
             var sql = conexion.createStatement();
             var fila = sql.executeQuery("SELECT nombre, descripcion FROM evento WHERE id = 25")) {
            assertThat(fila.next()).isTrue();
            assertThat(fila.getString("nombre")).isEqualTo("Evento anterior");
            assertThat(fila.getString("descripcion")).isEqualTo("Dato conservado");
        }
    }

    private String url(String nombre) {
        return "jdbc:h2:file:" + temporal.resolve(nombre).toAbsolutePath().toString().replace('\\', '/');
    }
}

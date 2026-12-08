package daw2a.gestioneventos;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.sql.DriverManager;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "POSTGRES_TEST_URL", matches = ".+")
class PostgresMigrationTest {
    @Test
    void actualizaDatosV1EnPostgres() throws Exception {
        String url = System.getenv("POSTGRES_TEST_URL");
        String user = System.getenv("POSTGRES_TEST_USER");
        String password = System.getenv("POSTGRES_TEST_PASSWORD");
        String schema = "upgrade_" + UUID.randomUUID().toString().replace("-", "");
        var config = Flyway.configure().dataSource(url, user, password).schemas(schema).defaultSchema(schema);
        assertEquals(1, config.target("1").load().migrate().migrationsExecuted);
        try (var connection = DriverManager.getConnection(url, user, password); var sql = connection.createStatement()) {
            sql.executeUpdate("INSERT INTO " + schema + ".organizador (id, nombre) VALUES (10, 'Anterior')");
            sql.executeUpdate("INSERT INTO " + schema + ".evento (id, nombre, descripcion, tipo, organizador_id) VALUES (20, 'Evento anterior', 'Descripcion anterior', 'CONGRESO', 10)");
            sql.executeUpdate("INSERT INTO " + schema + ".participante (id, nombre, usuario, contrasenia, evento_id) VALUES (30, 'Ana', 'usuario', 'hash', 20)");
        }
        assertEquals(2, Flyway.configure().dataSource(url, user, password).schemas(schema).defaultSchema(schema).load().migrate().migrationsExecuted);
        try (var connection = DriverManager.getConnection(url, user, password); var sql = connection.createStatement()) {
            try (var rows = sql.executeQuery("SELECT e.descripcion, p.usuario FROM " + schema + ".evento e JOIN " + schema + ".participante p ON p.evento_id=e.id WHERE e.id=20 AND e.organizador_id=10")) {
                assertTrue(rows.next());
                assertEquals("Descripcion anterior", rows.getString(1));
                assertEquals("usuario", rows.getString(2));
            }
            sql.executeUpdate("UPDATE " + schema + ".evento SET descripcion='" + "x".repeat(500) + "' WHERE id=20");
            sql.executeUpdate("INSERT INTO " + schema + ".usuario (username, email, password_hash, rol) VALUES ('ana', 'ana@example.com', 'hash', 'PARTICIPANTE')");
            assertThrows(java.sql.SQLException.class, () -> sql.executeUpdate("INSERT INTO " + schema + ".usuario (username, email, password_hash, rol) VALUES ('ana', 'otra@example.com', 'hash', 'PARTICIPANTE')"));
        }
    }
}

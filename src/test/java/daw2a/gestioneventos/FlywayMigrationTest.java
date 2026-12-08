package daw2a.gestioneventos;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.DriverManager;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FlywayMigrationTest {
    @Test
    void creaEsquemaEnBaseVacia() throws Exception {
        String url = "jdbc:h2:mem:empty_" + UUID.randomUUID().toString().replace("-", "") + ";DB_CLOSE_DELAY=-1";
        Flyway flyway = Flyway.configure().dataSource(url, "sa", "").load();
        assertEquals(3, flyway.migrate().migrationsExecuted);
        try (var connection = DriverManager.getConnection(url, "sa", "");
             var sql = connection.createStatement()) {
            assertThrows(java.sql.SQLException.class, () -> sql.executeUpdate(
                    "INSERT INTO evento (id, nombre, descripcion, tipo, organizador_id) VALUES (1, 'Evento', 'Descripcion', 'CONGRESO', 999)"));
            sql.executeUpdate("INSERT INTO organizador (id, nombre) VALUES (1, 'Organizador')");
            sql.executeUpdate("INSERT INTO evento (id, nombre, descripcion, tipo, organizador_id) VALUES (1, 'Evento', 'Descripcion', 'CONGRESO', 1)");
            assertThrows(java.sql.SQLException.class, () -> sql.executeUpdate(
                    "INSERT INTO evento (id, nombre, descripcion, tipo) VALUES (2, 'Evento', 'Descripcion', 'CONGRESO')"));
            assertThrows(java.sql.SQLException.class, () -> sql.executeUpdate(
                    "INSERT INTO participante (id, nombre, usuario, contrasenia, evento_id) VALUES (1, 'Ana', 'usuario', 'hash', 999)"));
        }
    }

    @Test
    void migraBaseExistenteSinPerderDatos() throws Exception {
        String url = "jdbc:h2:mem:migration_" + UUID.randomUUID().toString().replace("-", "") + ";DB_CLOSE_DELAY=-1";
        Flyway v1 = Flyway.configure().dataSource(url, "sa", "").target("1").load();
        assertEquals(1, v1.migrate().migrationsExecuted);

        try (var connection = DriverManager.getConnection(url, "sa", "");
             var sql = connection.createStatement()) {
            sql.executeUpdate("INSERT INTO organizador (id, nombre) VALUES (10, 'Organizador anterior')");
            sql.executeUpdate("INSERT INTO evento (id, nombre, descripcion, tipo, organizador_id) VALUES (20, 'Evento anterior', 'Descripcion anterior', 'CONGRESO', 10)");
            sql.executeUpdate("INSERT INTO participante (id, nombre, usuario, contrasenia, evento_id) VALUES (30, 'Ana', 'usuario', 'hash', 20)");
        }

        Flyway actual = Flyway.configure().dataSource(url, "sa", "").load();
        assertEquals(2, actual.migrate().migrationsExecuted);
        assertEquals(0, actual.migrate().migrationsExecuted);
        try (var connection = DriverManager.getConnection(url, "sa", "");
             var sql = connection.createStatement()) {
            try (var rows = sql.executeQuery("SELECT e.nombre, e.descripcion, p.usuario FROM evento e JOIN participante p ON p.evento_id=e.id WHERE e.id=20 AND e.organizador_id=10")) {
                assertTrue(rows.next());
                assertEquals("Evento anterior", rows.getString(1));
                assertEquals("Descripcion anterior", rows.getString(2));
                assertEquals("usuario", rows.getString(3));
            }
            sql.executeUpdate("UPDATE evento SET descripcion = '" + "x".repeat(500) + "' WHERE id=20");
            sql.executeUpdate("INSERT INTO usuario (username, email, password_hash, rol) VALUES ('ana', 'ana@example.com', 'hash', 'PARTICIPANTE')");
            assertThrows(java.sql.SQLException.class, () -> sql.executeUpdate("INSERT INTO usuario (username, email, password_hash, rol) VALUES ('ana', 'otra@example.com', 'hash', 'PARTICIPANTE')"));
        }
    }
}

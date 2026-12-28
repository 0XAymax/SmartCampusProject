package com.demo.smartcampus.club;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClubMigrationTest {
    @Test
    void migrationResetsUnassignedFlagsAndPreservesClubOnManagerDeletion() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:club_migration;MODE=PostgreSQL");
             Statement sql = connection.createStatement()) {
            sql.execute("CREATE TABLE users (id UUID PRIMARY KEY, role VARCHAR(20), club_manager BOOLEAN NOT NULL)");
            sql.execute("CREATE TABLE reservations (id UUID PRIMARY KEY)");
            sql.execute("INSERT INTO users VALUES ('00000000-0000-0000-0000-000000000001', 'TEACHER', TRUE)");
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/migration/V13__clubs.sql"));
            try (ResultSet rows = sql.executeQuery("SELECT club_manager FROM users")) {
                assertTrue(rows.next()); assertFalse(rows.getBoolean(1));
            }
            assertThrows(SQLException.class, () -> sql.execute("UPDATE users SET club_manager = TRUE"));
            sql.execute("INSERT INTO clubs VALUES ('00000000-0000-0000-0000-000000000002', 'Club', "
                    + "'00000000-0000-0000-0000-000000000001', TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
            sql.execute("INSERT INTO reservations VALUES ('00000000-0000-0000-0000-000000000003', "
                    + "'00000000-0000-0000-0000-000000000002')");
            sql.execute("DELETE FROM users");
            try (ResultSet rows = sql.executeQuery("SELECT manager_id FROM clubs")) {
                assertTrue(rows.next()); assertNull(rows.getObject(1));
            }
            sql.execute("DELETE FROM clubs");
            try (ResultSet rows = sql.executeQuery("SELECT club_id FROM reservations")) {
                assertTrue(rows.next()); assertNull(rows.getObject(1));
            }
        }
    }
}

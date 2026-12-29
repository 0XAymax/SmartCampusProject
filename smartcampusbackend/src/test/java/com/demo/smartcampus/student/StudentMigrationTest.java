package com.demo.smartcampus.student;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentMigrationTest {
    @Test
    void existingUsersStayEnrolledWithoutStudiesAndInvalidStudiesAreRefused() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:student_migration;MODE=PostgreSQL");
             Statement sql = connection.createStatement()) {
            sql.execute("CREATE TABLE users (id INTEGER PRIMARY KEY, role VARCHAR(20) NOT NULL)");
            sql.execute("INSERT INTO users VALUES (1, 'STUDENT'), (2, 'STUDENT'), (3, 'TEACHER')");
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/migration/V15__student_studies.sql"));
            try (ResultSet rows = sql.executeQuery("SELECT enrolment, programme FROM users WHERE id = 1")) {
                assertTrue(rows.next());
                assertEquals("ENROLLED", rows.getString(1));
                assertNull(rows.getString(2));
            }
            sql.execute("UPDATE users SET massar_code = 'X000000001', programme = 'GI', study_year = 2 WHERE id = 1");
            assertThrows(SQLException.class, () -> sql.execute("UPDATE users SET massar_code = 'X000000001' WHERE id = 2"));
            assertThrows(SQLException.class, () -> sql.execute("UPDATE users SET programme = 'GI' WHERE id = 2"));
            assertThrows(SQLException.class, () -> sql.execute("UPDATE users SET programme = 'GI', study_year = 1 WHERE id = 3"));
            assertThrows(SQLException.class, () -> sql.execute("UPDATE users SET enrolment = 'LEFT' WHERE id = 2"));
        }
    }
}

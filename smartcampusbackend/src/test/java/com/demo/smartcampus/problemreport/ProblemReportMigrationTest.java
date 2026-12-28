package com.demo.smartcampus.problemreport;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProblemReportMigrationTest {
    @Test
    void migrationPreservesReportsOnUserDeletionAndCascadesRoomDeletion() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:report_migration;MODE=PostgreSQL")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE users (id UUID PRIMARY KEY)");
                statement.execute("CREATE TABLE classrooms (id UUID PRIMARY KEY)");
                ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/migration/V12__problem_reports.sql"));
                statement.execute("INSERT INTO users VALUES ('00000000-0000-0000-0000-000000000001')");
                statement.execute("INSERT INTO classrooms VALUES ('00000000-0000-0000-0000-000000000002')");
                statement.execute("""
                        INSERT INTO problem_reports VALUES (
                          '00000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000002',
                          '00000000-0000-0000-0000-000000000001', 'OTHER', 'Broken', 'OPEN', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                        """);
                statement.execute("DELETE FROM users");
                try (ResultSet result = statement.executeQuery("SELECT reporter_id FROM problem_reports")) {
                    assertTrue(result.next());
                    assertNull(result.getObject(1));
                }
                statement.execute("DELETE FROM classrooms");
                try (ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM problem_reports")) {
                    assertTrue(result.next());
                    assertEquals(0, result.getInt(1));
                }
            }
        }
    }
}

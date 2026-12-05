package com.studia.aplikacja_trenerska;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("test")
class WorkoutSessionMigrationIntegrationTests {
    private static final Instant TIME = Instant.parse("2026-01-15T12:00:00Z");
    @Autowired DataSource dataSource;
    @MockitoBean JavaMailSender mailSender;

    @ParameterizedTest
    @ValueSource(strings = {"8", "9"})
    void upgradeBackfillsHistoricalGroupsAndStillAcceptsOlderRuntimeInserts(String version) throws Exception {
        String schema = "session_upgrade_" + UUID.randomUUID().toString().replace("-", "");
        try {
            // The test profile supplies this compatibility domain in public; isolated H2 schemas need their own.
            try (var connection = dataSource.getConnection()) {
                if ("H2".equals(connection.getMetaData().getDatabaseProductName())) {
                    try (var statement = connection.createStatement()) {
                        statement.execute("CREATE SCHEMA " + schema);
                        statement.execute("CREATE DOMAIN " + schema + ".TIMESTAMPTZ AS TIMESTAMP WITH TIME ZONE");
                    }
                }
            }
            flyway(schema, version).migrate();
            List<String> before;
            long firstUser, secondUser, exercise;
            try (var connection = dataSource.getConnection();
                 var schemaScope = DatabaseSchemaScope.use(connection, schema)) {
                try (var statement = connection.createStatement()) {
                    statement.executeUpdate("INSERT INTO users (email,password_hash,display_name,role,enabled,token_version) "
                            + "VALUES ('first@example.test','unchanged-hash','Existing','USER',TRUE,4),"
                            + "('second@example.test','other-hash','Other','USER',TRUE,7)");
                }
                firstUser = scalar(connection, "SELECT id FROM users WHERE email='first@example.test'");
                secondUser = scalar(connection, "SELECT id FROM users WHERE email='second@example.test'");
                exercise = scalar(connection, "SELECT MIN(id) FROM exercises");
                insertResult(connection, 1, firstUser, exercise, TIME, "Plan A", "Day A", 1);
                insertResult(connection, 2, firstUser, exercise, TIME, "Plan A", "Day A", 2);
                insertResult(connection, 3, firstUser, exercise, TIME, "Plan A", "Day B", 1);
                insertResult(connection, 4, firstUser, exercise, TIME, "Plan B", "Day A", 1);
                insertResult(connection, 5, firstUser, exercise, TIME.plusSeconds(15 * 86400), "Plan A", "Day A", 1);
                insertResult(connection, 6, secondUser, exercise, TIME, "Plan A", "Day A", 1);
                before = resultSnapshots(connection);
            }

            Flyway latest = flyway(schema, "10");
            assertThat(latest.migrate().migrationsExecuted).isEqualTo(version.equals("8") ? 2 : 1);
            assertThat(latest.migrate().migrationsExecuted).isZero();
            try (var connection = dataSource.getConnection();
                 var schemaScope = DatabaseSchemaScope.use(connection, schema)) {
                assertThat(resultSnapshots(connection)).isEqualTo(before);
                try (var statement = connection.createStatement();
                     var rows = statement.executeQuery("SELECT id,session_id FROM exercise_results ORDER BY id")) {
                    for (int id = 1; id <= 6; id++) {
                        assertThat(rows.next()).isTrue();
                        assertThat(rows.getObject(1, UUID.class)).isEqualTo(new UUID(0, id));
                        assertThat(rows.getObject(2, UUID.class)).isEqualTo(new UUID(0, id == 2 ? 1 : id));
                    }
                    assertThat(rows.next()).isFalse();
                }
                try (var statement = connection.createStatement();
                     var rows = statement.executeQuery("SELECT password_hash,token_version FROM users WHERE id=" + firstUser)) {
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getString(1)).isEqualTo("unchanged-hash");
                    assertThat(rows.getInt(2)).isEqualTo(4);
                }
                // A rollback must remain able to execute the old INSERT, which omits session_id.
                insertResult(connection, 7, firstUser, exercise, TIME.plusSeconds(3600), "Legacy plan", "Legacy day", 1);
                try (var statement = connection.createStatement();
                     var rows = statement.executeQuery("SELECT session_id FROM exercise_results WHERE id='" + new UUID(0, 7) + "'")) {
                    assertThat(rows.next()).isTrue();
                    assertThat(rows.getObject(1)).isNull();
                }
                assertHypertablePreservedWhenAvailable(connection, schema);
            }
        } finally {
            try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
                statement.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            }
        }
    }

    private Flyway flyway(String schema, String target) {
        return Flyway.configure().dataSource(dataSource).locations("classpath:db/migration")
                .schemas(schema).defaultSchema(schema).target(target).load();
    }

    private long scalar(Connection connection, String sql) throws Exception {
        try (var statement = connection.createStatement(); var rows = statement.executeQuery(sql)) {
            assertThat(rows.next()).isTrue();
            return rows.getLong(1);
        }
    }

    private void insertResult(Connection connection, int id, long user, long exercise, Instant time,
            String plan, String day, int setNo) throws Exception {
        try (var statement = connection.prepareStatement("INSERT INTO exercise_results "
                + "(id,time,user_id,exercise_id,exercise_name,plan_name,day_name,set_no,reps,weight) VALUES (?,?,?,?,?,?,?,?,?,?)")) {
            statement.setObject(1, new UUID(0, id));
            statement.setTimestamp(2, Timestamp.from(time));
            statement.setLong(3, user);
            statement.setLong(4, exercise);
            statement.setString(5, "Existing exercise");
            statement.setString(6, plan);
            statement.setString(7, day);
            statement.setInt(8, setNo);
            statement.setInt(9, 8);
            statement.setBigDecimal(10, new java.math.BigDecimal("42.75"));
            statement.executeUpdate();
        }
    }

    private List<String> resultSnapshots(Connection connection) throws Exception {
        List<String> snapshots = new ArrayList<>();
        try (var statement = connection.createStatement(); var rows = statement.executeQuery(
                "SELECT id,time,user_id,exercise_id,exercise_name,plan_name,day_name,set_no,reps,weight FROM exercise_results ORDER BY id")) {
            while (rows.next()) {
                snapshots.add(rows.getObject(1, UUID.class) + "|" + rows.getTimestamp(2).toInstant() + "|"
                        + rows.getLong(3) + "|" + rows.getLong(4) + "|" + rows.getString(5) + "|" + rows.getString(6) + "|"
                        + rows.getString(7) + "|" + rows.getInt(8) + "|" + rows.getInt(9) + "|" + rows.getBigDecimal(10));
            }
        }
        return snapshots;
    }

    private void assertHypertablePreservedWhenAvailable(Connection connection, String schema) throws Exception {
        if (!"PostgreSQL".equals(connection.getMetaData().getDatabaseProductName())) return;
        try (var statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT EXISTS (SELECT 1 FROM pg_extension WHERE extname='timescaledb')")) {
            rows.next();
            if (!rows.getBoolean(1)) return;
        }
        try (var statement = connection.prepareStatement("SELECT COUNT(*) FROM timescaledb_information.hypertables "
                + "WHERE hypertable_schema=? AND hypertable_name='exercise_results'")) {
            statement.setString(1, schema);
            try (var rows = statement.executeQuery()) {
                rows.next();
                assertThat(rows.getInt(1)).isEqualTo(1);
            }
        }
    }
}

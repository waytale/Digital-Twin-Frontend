package hu.digital_twin.config;

import hu.digital_twin.model.LocalDateTimeAttributeConverter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SchemaInitializerTest {

    @Test
    void storesLocalDateTimeAsSqliteTimestampText() {
        LocalDateTime value = LocalDateTime.of(2026, 12, 3, 9, 37, 33, 371_000_000);
        LocalDateTimeAttributeConverter converter =
                new LocalDateTimeAttributeConverter();

        assertEquals(
                "2026-12-03 09:37:33.371",
                converter.convertToDatabaseColumn(value)
        );
        assertEquals(
                value,
                converter.convertToEntityAttribute("2026-12-03 09:37:33.371")
        );
    }

    @Test
    void migratesLegacyEpochMillisecondExperimentTimestamps(
            @TempDir Path tempDirectory
    ) throws SQLException {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.sqlite.JDBC");
        dataSource.setUrl(
                "jdbc:sqlite:" + tempDirectory.resolve("schema-test.db")
        );

        SchemaInitializer.initializeSchema(dataSource);

        String epochMillis = "1796287053371";
        insertExperiment(dataSource, "legacy", epochMillis, epochMillis);
        insertExperiment(
                dataSource,
                "formatted",
                "2026-12-03 09:37:33.371",
                null
        );
        insertSimulationRun(dataSource, epochMillis, epochMillis);
        insertPredictionResult(dataSource, "legacy", epochMillis);

        SchemaInitializer.initializeSchema(dataSource);

        String expectedTimestamp = Instant.ofEpochMilli(
                        Long.parseLong(epochMillis)
                )
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS"));
        assertEquals(
                expectedTimestamp,
                readTimestamp(dataSource, "created_at", "legacy")
        );
        assertEquals(
                expectedTimestamp,
                readTimestamp(dataSource, "updated_at", "legacy")
        );
        assertEquals(
                "2026-12-03 09:37:33.371",
                readTimestamp(dataSource, "created_at", "formatted")
        );
        assertNull(
                readTimestamp(dataSource, "updated_at", "formatted")
        );
        assertEquals(
                expectedTimestamp,
                readTimestamp(dataSource, "started_at", "1", "simulation_run")
        );
        assertEquals(
                expectedTimestamp,
                readTimestamp(dataSource, "completed_at", "1", "simulation_run")
        );
        assertEquals(
                expectedTimestamp,
                readTimestamp(dataSource, "created_at", "1", "prediction_result")
        );
    }

    private static void insertExperiment(
            DriverManagerDataSource dataSource,
            String id,
            String createdAt,
            String updatedAt
    ) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     """
                     INSERT INTO experiment (
                         experiment_id, status, created_at, updated_at
                     ) VALUES (?, ?, ?, ?)
                     """
             )) {
            statement.setString(1, id);
            statement.setString(2, "DRAFT");
            statement.setString(3, createdAt);
            statement.setString(4, updatedAt);
            statement.executeUpdate();
        }
    }

    private static String readTimestamp(
            DriverManagerDataSource dataSource,
            String column,
            String id
    ) throws SQLException {
        return readTimestamp(dataSource, column, id, "experiment");
    }

    private static String readTimestamp(
            DriverManagerDataSource dataSource,
            String column,
            String id,
            String table
    ) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT " + column + " FROM " + table
                             + " WHERE "
                             + ("experiment".equals(table)
                                     ? "experiment_id"
                                     : "id")
                             + " = ?"
             )) {
            statement.setString(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getString(1) : null;
            }
        }
    }

    private static void insertSimulationRun(
            DriverManagerDataSource dataSource,
            String startedAt,
            String completedAt
    ) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     """
                     INSERT INTO simulation_run (
                         simulation_type, status, started_at, completed_at
                     ) VALUES (?, ?, ?, ?)
                     """
             )) {
            statement.setString(1, "baseline");
            statement.setString(2, "RUNNING");
            statement.setString(3, startedAt);
            statement.setString(4, completedAt);
            statement.executeUpdate();
        }
    }

    private static void insertPredictionResult(
            DriverManagerDataSource dataSource,
            String experimentId,
            String createdAt
    ) throws SQLException {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     """
                     INSERT INTO prediction_result (
                         experiment_id, model_type, prediction_json, created_at
                     ) VALUES (?, ?, ?, ?)
                     """
             )) {
            statement.setString(1, experimentId);
            statement.setString(2, "lr");
            statement.setString(3, "{}");
            statement.setString(4, createdAt);
            statement.executeUpdate();
        }
    }
}

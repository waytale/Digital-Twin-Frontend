package hu.digital_twin.config;

import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

// Segédosztály, amely inicializálja az adatbázis sémát egy SQL fájl alapján
public class SchemaInitializer {
    private static final Pattern EPOCH_MILLIS = Pattern.compile("\\d{13}");
    private static final DateTimeFormatter SQLITE_TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final List<TimestampColumn> TIMESTAMP_COLUMNS = List.of(
            new TimestampColumn("experiment", "experiment_id", "created_at"),
            new TimestampColumn("experiment", "experiment_id", "updated_at"),
            new TimestampColumn("prediction_result", "id", "created_at"),
            new TimestampColumn("simulation_run", "id", "started_at"),
            new TimestampColumn("simulation_run", "id", "completed_at")
    );

    // Statikus metódus, amely lefuttatja a "schema.sql" szkriptet a megadott DataSource-on
    public static void initializeSchema(DataSource dataSource) {
        // Létrehoz egy SQL szkript futtatót, amely képes osztályútvonalról betölteni erőforrásokat
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();

        // Hozzáadja a 'schema.sql' fájlt, amelynek az adatbázis sémát kell definiálnia (CREATE TABLE stb.)
        populator.addScript(new ClassPathResource("schema.sql"));

        // Lefuttatja a szkriptet a megadott DataSource-on
        populator.execute(dataSource);
        migrateLegacyTimestamps(dataSource);
    }

    private static void migrateLegacyTimestamps(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            addColumnIfMissing(connection, "experiment", "display_name");
            addColumnIfMissing(connection, "load_profile", "description");
            for (TimestampColumn timestampColumn : TIMESTAMP_COLUMNS) {
                migrateTimestampColumn(connection, timestampColumn);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Could not migrate legacy database schema.",
                    exception
            );
        }
    }

    private static void addColumnIfMissing(
            Connection connection,
            String table,
            String column
    ) throws SQLException {
        boolean columnExists = false;
        try (Statement statement = connection.createStatement();
             ResultSet columns = statement.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (columns.next()) {
                if (column.equals(columns.getString("name"))) {
                    columnExists = true;
                    break;
                }
            }
        }

        if (!columnExists) {
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(
                        "ALTER TABLE " + table + " ADD COLUMN " + column + " TEXT"
                );
            }
        }
    }

    private static void migrateTimestampColumn(
            Connection connection,
            TimestampColumn timestampColumn
    ) throws SQLException {
        List<TimestampRow> timestamps = new ArrayList<>();
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT " + timestampColumn.idColumn() + ", "
                        + timestampColumn.timestampColumn()
                        + " FROM " + timestampColumn.tableName()
                        + " WHERE " + timestampColumn.timestampColumn()
                        + " IS NOT NULL"
        );
             ResultSet resultSet = select.executeQuery()) {
            while (resultSet.next()) {
                timestamps.add(new TimestampRow(
                        resultSet.getString(timestampColumn.idColumn()),
                        resultSet.getString(timestampColumn.timestampColumn())
                ));
            }
        }

        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE " + timestampColumn.tableName()
                        + " SET " + timestampColumn.timestampColumn()
                        + " = ? WHERE " + timestampColumn.idColumn() + " = ?"
        )) {
            for (TimestampRow timestamp : timestamps) {
                String value = timestamp.value().trim();
                if (!EPOCH_MILLIS.matcher(value).matches()) {
                    continue;
                }

                String formatted = Instant.ofEpochMilli(Long.parseLong(value))
                        .atZone(ZoneId.systemDefault())
                        .toLocalDateTime()
                        .format(SQLITE_TIMESTAMP_FORMAT);
                update.setString(1, formatted);
                update.setString(2, timestamp.id());
                update.addBatch();
            }
            update.executeBatch();
        }
    }

    private record TimestampRow(String id, String value) {}

    private record TimestampColumn(
            String tableName,
            String idColumn,
            String timestampColumn
    ) {}
}

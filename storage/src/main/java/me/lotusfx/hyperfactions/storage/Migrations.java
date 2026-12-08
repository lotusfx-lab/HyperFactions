package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.storage.StorageException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Applies immutable, versioned SQL scripts to the database. New versions are added to
 * {@link #MIGRATIONS}; already released scripts must never be edited.
 */
final class Migrations {
    private static final List<Migration> MIGRATIONS = Collections.unmodifiableList(Arrays.asList(
            new Migration(1, "init", "V1__init.sql")
    ));

    private Migrations() {
    }

    static void apply(final Database database) {
        try (Connection connection = database.dataSource().getConnection()) {
            final boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                final String versionTableRaw = database.tablePrefix() + "schema_version";
                execute(connection, database.dialect().schemaVersionDdl(versionTableRaw));
                final Set<Integer> applied = appliedVersions(connection,
                        database.dialect().quote(versionTableRaw));
                for (final Migration migration : MIGRATIONS) {
                    if (applied.contains(Integer.valueOf(migration.getVersion()))) {
                        continue;
                    }
                    runMigration(connection, database, migration);
                }
                connection.commit();
            } catch (final SQLException exception) {
                rollbackQuietly(connection);
                throw new StorageException("database migration failed: " + exception.getMessage(),
                        exception);
            } catch (final RuntimeException exception) {
                rollbackQuietly(connection);
                throw exception;
            } finally {
                try {
                    connection.setAutoCommit(autoCommit);
                } catch (final SQLException ignored) {
                    // The connection is about to be returned to the pool.
                }
            }
        } catch (final SQLException exception) {
            throw new StorageException("database migration failed: " + exception.getMessage(),
                    exception);
        }
    }

    private static Set<Integer> appliedVersions(final Connection connection,
                                                final String versionTable) throws SQLException {
        final Set<Integer> versions = new HashSet<Integer>();
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT version FROM " + versionTable);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                versions.add(Integer.valueOf(resultSet.getInt(1)));
            }
        }
        return versions;
    }

    private static void runMigration(final Connection connection, final Database database,
                                     final Migration migration) throws SQLException {
        final String resource = "/db/" + database.dialect().resourceFolder() + '/'
                + migration.getResource();
        final String script = readResource(resource).replace("${prefix}", database.tablePrefix());
        for (final String statement : splitStatements(script)) {
            execute(connection, statement);
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO " + database.dialect().quote(database.tablePrefix() + "schema_version")
                        + " (version, name, applied_at) VALUES (?, ?, ?)")) {
            statement.setInt(1, migration.getVersion());
            statement.setString(2, migration.getName());
            statement.setLong(3, System.currentTimeMillis());
            statement.executeUpdate();
        }
    }

    private static void execute(final Connection connection, final String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private static String readResource(final String resource) {
        try (InputStream stream = Migrations.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new StorageException("missing database migration resource: " + resource);
            }
            final ByteArrayOutputStream output = new ByteArrayOutputStream();
            final byte[] buffer = new byte[8192];
            int read;
            while ((read = stream.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return new String(output.toByteArray(), StandardCharsets.UTF_8);
        } catch (final IOException exception) {
            throw new StorageException("cannot read database migration " + resource, exception);
        }
    }

    private static List<String> splitStatements(final String script) {
        final StringBuilder cleaned = new StringBuilder();
        final String[] lines = script.split("\\r?\\n");
        for (final String line : lines) {
            if (!line.trim().startsWith("--")) {
                cleaned.append(line).append('\n');
            }
        }
        final List<String> statements = new ArrayList<String>();
        for (final String part : cleaned.toString().split(";")) {
            final String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                statements.add(trimmed);
            }
        }
        return statements;
    }

    private static void rollbackQuietly(final Connection connection) {
        try {
            connection.rollback();
        } catch (final SQLException ignored) {
            // Preserve the original failure.
        }
    }

    /**
     * One immutable migration script.
     */
    static final class Migration {
        private final int version;
        private final String name;
        private final String resource;

        Migration(final int version, final String name, final String resource) {
            this.version = version;
            this.name = name;
            this.resource = resource;
        }

        int getVersion() {
            return version;
        }

        String getName() {
            return name;
        }

        String getResource() {
            return resource;
        }
    }
}

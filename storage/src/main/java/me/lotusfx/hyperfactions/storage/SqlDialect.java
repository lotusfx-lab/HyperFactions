package me.lotusfx.hyperfactions.storage;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * SQL syntax differences between the supported JDBC databases.
 */
enum SqlDialect {
    SQLITE("org.sqlite.JDBC", '"', "sqlite"),
    MYSQL("com.mysql.cj.jdbc.Driver", '`', "mysql"),
    POSTGRESQL("org.postgresql.Driver", '"', "postgres"),
    H2("org.h2.Driver", '"', "h2");

    private final String driverClassName;
    private final char quote;
    private final String resourceFolder;

    SqlDialect(final String driverClassName, final char quote, final String resourceFolder) {
        this.driverClassName = driverClassName;
        this.quote = quote;
        this.resourceFolder = resourceFolder;
    }

    static SqlDialect of(final me.lotusfx.hyperfactions.api.storage.StorageType type) {
        switch (type) {
            case MYSQL:
                return MYSQL;
            case POSTGRESQL:
                return POSTGRESQL;
            case H2:
                return H2;
            case SQLITE:
            default:
                return SQLITE;
        }
    }

    String driverClassName() {
        return driverClassName;
    }

    String resourceFolder() {
        return resourceFolder;
    }

    String quote(final String identifier) {
        final String escaped = identifier.replace(String.valueOf(quote), String.valueOf(quote) + quote);
        return quote + escaped + quote;
    }

    String jdbcUrl(final SqlStorageConfig config) {
        switch (this) {
            case MYSQL:
                return "jdbc:mysql://" + config.getHost() + ':' + config.getPort() + '/'
                        + config.getDatabase()
                        + "?useSSL=" + config.isSsl()
                        + "&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=UTF-8"
                        + "&serverTimezone=UTC";
            case POSTGRESQL:
                return "jdbc:postgresql://" + config.getHost() + ':' + config.getPort() + '/'
                        + config.getDatabase()
                        + "?sslmode=" + (config.isSsl() ? "require" : "disable");
            case H2:
                return "jdbc:h2:" + config.getDatabase();
            case SQLITE:
            default:
                return "jdbc:sqlite:" + config.getSqliteFile();
        }
    }

    String schemaVersionDdl(final String table) {
        final String body = "version INT NOT NULL PRIMARY KEY, "
                + "name VARCHAR(128) NOT NULL, applied_at BIGINT NOT NULL";
        if (this == MYSQL) {
            return "CREATE TABLE IF NOT EXISTS " + quote(table) + " (" + body
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";
        }
        return "CREATE TABLE IF NOT EXISTS " + quote(table) + " (" + body + ')';
    }

    String limitClause() {
        return " LIMIT ?";
    }

    String limitOffsetClause() {
        return " LIMIT ? OFFSET ?";
    }

    String forUpdateClause() {
        return this == SQLITE ? "" : " FOR UPDATE";
    }

    void bindBoolean(final PreparedStatement statement, final int index, final boolean value)
            throws SQLException {
        if (this == POSTGRESQL || this == H2) {
            statement.setBoolean(index, value);
        } else {
            statement.setInt(index, value ? 1 : 0);
        }
    }

    boolean readBoolean(final ResultSet resultSet, final String column) throws SQLException {
        if (this == POSTGRESQL || this == H2) {
            return resultSet.getBoolean(column);
        }
        return resultSet.getInt(column) != 0;
    }

    void bindMoney(final PreparedStatement statement, final int index, final java.math.BigDecimal value)
            throws SQLException {
        if (this == SQLITE) {
            statement.setString(index, value.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
        } else {
            statement.setBigDecimal(index, value.setScale(2, java.math.RoundingMode.HALF_UP));
        }
    }

    java.math.BigDecimal readMoney(final ResultSet resultSet, final String column) throws SQLException {
        if (this == SQLITE) {
            final String value = resultSet.getString(column);
            return value == null || value.isEmpty()
                    ? java.math.BigDecimal.ZERO : new java.math.BigDecimal(value);
        }
        final java.math.BigDecimal value = resultSet.getBigDecimal(column);
        return value == null ? java.math.BigDecimal.ZERO : value;
    }

    /**
     * Builds a portable upsert statement. {@code table} must already be quoted.
     */
    String upsert(final String table, final List<String> columns, final List<String> keyColumns) {
        final StringBuilder sql = new StringBuilder();
        final List<String> updateColumns = new ArrayList<String>(columns);
        updateColumns.removeAll(keyColumns);

        if (this == H2) {
            sql.append("MERGE INTO ").append(table).append(" (");
            appendQuoted(sql, columns);
            sql.append(") KEY (");
            appendQuoted(sql, keyColumns);
            sql.append(") VALUES (");
            appendPlaceholders(sql, columns.size());
            sql.append(')');
            return sql.toString();
        }

        sql.append("INSERT INTO ").append(table).append(" (");
        appendQuoted(sql, columns);
        sql.append(") VALUES (");
        appendPlaceholders(sql, columns.size());
        sql.append(')');

        if (this == MYSQL) {
            sql.append(" ON DUPLICATE KEY UPDATE ");
            final List<String> update = updateColumns.isEmpty() ? keyColumns : updateColumns;
            for (int i = 0; i < update.size(); i++) {
                if (i > 0) {
                    sql.append(", ");
                }
                final String column = quote(update.get(i));
                sql.append(column).append("=VALUES(").append(column).append(')');
            }
        } else {
            sql.append(" ON CONFLICT (");
            appendQuoted(sql, keyColumns);
            sql.append(')');
            if (updateColumns.isEmpty()) {
                sql.append(" DO NOTHING");
            } else {
                sql.append(" DO UPDATE SET ");
                for (int i = 0; i < updateColumns.size(); i++) {
                    if (i > 0) {
                        sql.append(", ");
                    }
                    final String column = quote(updateColumns.get(i));
                    sql.append(column).append("=EXCLUDED.").append(column);
                }
            }
        }
        return sql.toString();
    }

    private void appendQuoted(final StringBuilder sql, final List<String> columns) {
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                sql.append(", ");
            }
            sql.append(quote(columns.get(i)));
        }
    }

    static List<String> quoted(final SqlDialect dialect, final String... columns) {
        final List<String> result = new ArrayList<String>(columns.length);
        for (final String column : columns) {
            result.add(dialect.quote(column));
        }
        return result;
    }

    static List<String> list(final String... values) {
        return Arrays.asList(values);
    }

    private static void appendPlaceholders(final StringBuilder sql, final int count) {
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                sql.append(", ");
            }
            sql.append('?');
        }
    }

    /**
     * Returns true when the exception represents a unique/primary-key violation.
     */
    static boolean isDuplicateKey(final SQLException exception) {
        final String state = exception.getSQLState();
        if (state != null && state.startsWith("23")) {
            return true;
        }
        final int code = exception.getErrorCode();
        if (code == 1062 || code == 2601 || code == 23505) {
            return true;
        }
        if (code == 19) {
            final String message = exception.getMessage();
            if (message != null) {
                final String upper = message.toUpperCase(Locale.ROOT);
                return upper.contains("UNIQUE") || upper.contains("PRIMARY KEY");
            }
        }
        return false;
    }

}

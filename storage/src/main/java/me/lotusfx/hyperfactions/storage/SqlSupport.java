package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.Location;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.UUID;

/**
 * Small JDBC binding and reading helpers shared by the repositories.
 */
final class SqlSupport {
    private SqlSupport() {
    }

    static void setUuid(final PreparedStatement statement, final int index, final UUID value)
            throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value.toString());
        }
    }

    static UUID getUuid(final ResultSet resultSet, final String column) throws SQLException {
        final String value = resultSet.getString(column);
        return value == null || value.isEmpty() ? null : UUID.fromString(value);
    }

    static void setInstant(final PreparedStatement statement, final int index, final Instant value)
            throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.BIGINT);
        } else {
            statement.setLong(index, value.toEpochMilli());
        }
    }

    static Instant getInstant(final ResultSet resultSet, final String column) throws SQLException {
        final long value = resultSet.getLong(column);
        return resultSet.wasNull() ? null : Instant.ofEpochMilli(value);
    }

    static void setNullableString(final PreparedStatement statement, final int index,
                                  final String value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }

    static String getString(final ResultSet resultSet, final String column) throws SQLException {
        final String value = resultSet.getString(column);
        return value == null ? "" : value;
    }

    static void setLocation(final PreparedStatement statement, final int index,
                            final Location location) throws SQLException {
        if (location == null) {
            statement.setNull(index, Types.VARCHAR);
            statement.setNull(index + 1, Types.DOUBLE);
            statement.setNull(index + 2, Types.DOUBLE);
            statement.setNull(index + 3, Types.DOUBLE);
            statement.setNull(index + 4, Types.REAL);
            statement.setNull(index + 5, Types.REAL);
            return;
        }
        statement.setString(index, location.getWorld());
        statement.setDouble(index + 1, location.getX());
        statement.setDouble(index + 2, location.getY());
        statement.setDouble(index + 3, location.getZ());
        statement.setFloat(index + 4, location.getYaw());
        statement.setFloat(index + 5, location.getPitch());
    }

    static Location getLocation(final ResultSet resultSet, final String worldColumn,
                                final String xColumn, final String yColumn, final String zColumn,
                                final String yawColumn, final String pitchColumn) throws SQLException {
        final String world = resultSet.getString(worldColumn);
        if (world == null) {
            return null;
        }
        return new Location(world, resultSet.getDouble(xColumn), resultSet.getDouble(yColumn),
                resultSet.getDouble(zColumn), resultSet.getFloat(yawColumn),
                resultSet.getFloat(pitchColumn));
    }

    static void setMoney(final PreparedStatement statement, final int index,
                         final BigDecimal value, final SqlDialect dialect) throws SQLException {
        dialect.bindMoney(statement, index, value);
    }

    static BigDecimal getMoney(final ResultSet resultSet, final String column,
                               final SqlDialect dialect) throws SQLException {
        return dialect.readMoney(resultSet, column);
    }

    static <E extends Enum<E>> E enumValue(final Class<E> type, final String value,
                                           final E fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (final IllegalArgumentException ignored) {
            return fallback;
        }
    }
}

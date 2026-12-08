package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.Location;
import me.lotusfx.hyperfactions.api.storage.FactionRepository;
import me.lotusfx.hyperfactions.api.storage.StorageException;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * JDBC faction repository with optimistic locking on the {@code version} column.
 */
final class JdbcFactionRepository extends AbstractJdbcRepository implements FactionRepository {
    private static final String COLUMNS = "id, name, name_lower, tag, description, color, motd, "
            + "leader_id, home_world, home_x, home_y, home_z, home_yaw, home_pitch, created_at, "
            + "open_flag, power_boost, shield_until, level, experience, tax_rate, flags, version";

    private final String table;
    private final String selectSql;
    private final String insertSql;
    private final String updateSql;

    JdbcFactionRepository(final Database database) {
        super(database);
        this.table = table("factions");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.insertSql = "INSERT INTO " + table + " (" + COLUMNS + ") VALUES ("
                + placeholders(23) + ')';
        this.updateSql = "UPDATE " + table + " SET name=?, name_lower=?, tag=?, description=?, "
                + "color=?, motd=?, leader_id=?, home_world=?, home_x=?, home_y=?, home_z=?, "
                + "home_yaw=?, home_pitch=?, created_at=?, open_flag=?, power_boost=?, "
                + "shield_until=?, level=?, experience=?, tax_rate=?, flags=?, version=? "
                + "WHERE id=? AND version=?";
    }

    @Override
    public CompletableFuture<Optional<Faction>> findById(final UUID id) {
        return async("find faction by id", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE id=?")) {
                SqlSupport.setUuid(statement, 1, id);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? Optional.of(read(resultSet)) : Optional.<Faction>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<Optional<Faction>> findByName(final String name) {
        return async("find faction by name", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE name_lower=?")) {
                statement.setString(1, normalizeName(name));
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? Optional.of(read(resultSet)) : Optional.<Faction>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<List<Faction>> findAll() {
        return async("find all factions", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " ORDER BY name_lower ASC");
                 ResultSet resultSet = statement.executeQuery()) {
                final List<Faction> factions = new ArrayList<Faction>();
                while (resultSet.next()) {
                    factions.add(read(resultSet));
                }
                return factions;
            }
        });
    }

    @Override
    public CompletableFuture<Faction> save(final Faction faction) {
        return async("save faction", connection -> {
            final boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                final Faction saved;
                if (faction.getVersion() <= 0L) {
                    try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
                        bindInsert(statement, faction, 1L);
                        statement.executeUpdate();
                    }
                    saved = faction.toBuilder().version(1L).build();
                } else {
                    final long newVersion = faction.getVersion() + 1L;
                    try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                        bindUpdate(statement, faction, newVersion);
                        final int affected = statement.executeUpdate();
                        if (affected == 0) {
                            throw new StorageException("optimistic lock conflict for faction "
                                    + faction.getId() + ": expected version "
                                    + faction.getVersion());
                        }
                    }
                    saved = faction.toBuilder().version(newVersion).build();
                }
                connection.commit();
                return saved;
            } catch (final SQLException exception) {
                rollback(connection);
                throw exception;
            } catch (final RuntimeException exception) {
                rollback(connection);
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> delete(final UUID id) {
        return async("delete faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE id=?")) {
                SqlSupport.setUuid(statement, 1, id);
                return Boolean.valueOf(statement.executeUpdate() > 0);
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> existsByName(final String name) {
        return async("check faction name", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT 1 FROM " + table + " WHERE name_lower=? LIMIT 1")) {
                statement.setString(1, normalizeName(name));
                try (ResultSet resultSet = statement.executeQuery()) {
                    return Boolean.valueOf(resultSet.next());
                }
            }
        });
    }

    @Override
    public CompletableFuture<List<Faction>> searchByName(final String query, final int limit) {
        return async("search factions", connection -> {
            final List<Faction> factions = new ArrayList<Faction>();
            if (limit <= 0) {
                return factions;
            }
            final String pattern = "%" + (query == null ? "" : query.toLowerCase(Locale.ROOT)) + "%";
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE name_lower LIKE ? OR LOWER(tag) LIKE ? "
                            + "ORDER BY name_lower ASC" + dialect().limitClause())) {
                statement.setString(1, pattern);
                statement.setString(2, pattern);
                statement.setInt(3, limit);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        factions.add(read(resultSet));
                    }
                }
            }
            return factions;
        });
    }

    @Override
    public CompletableFuture<Long> count() {
        return async("count factions", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM " + table);
                 ResultSet resultSet = statement.executeQuery()) {
                return Long.valueOf(resultSet.next() ? resultSet.getLong(1) : 0L);
            }
        });
    }

    private void bindInsert(final PreparedStatement statement, final Faction faction,
                            final long version) throws SQLException {
        SqlSupport.setUuid(statement, 1, faction.getId());
        statement.setString(2, faction.getName());
        statement.setString(3, normalizeName(faction.getName()));
        statement.setString(4, faction.getTag());
        statement.setString(5, faction.getDescription());
        statement.setString(6, faction.getColor());
        statement.setString(7, faction.getMotd());
        SqlSupport.setUuid(statement, 8, faction.getLeaderId());
        SqlSupport.setLocation(statement, 9, faction.getHome());
        SqlSupport.setInstant(statement, 15, faction.getCreatedAt());
        dialect().bindBoolean(statement, 16, faction.isOpen());
        statement.setDouble(17, faction.getPowerBoost());
        SqlSupport.setInstant(statement, 18, faction.getShieldUntil());
        statement.setInt(19, faction.getLevel());
        statement.setLong(20, faction.getExperience());
        SqlSupport.setMoney(statement, 21, faction.getTaxRate(), dialect());
        statement.setString(22, JsonSupport.writeStringMap(faction.getFlags()));
        statement.setLong(23, version);
    }

    private void bindUpdate(final PreparedStatement statement, final Faction faction,
                            final long newVersion) throws SQLException {
        statement.setString(1, faction.getName());
        statement.setString(2, normalizeName(faction.getName()));
        statement.setString(3, faction.getTag());
        statement.setString(4, faction.getDescription());
        statement.setString(5, faction.getColor());
        statement.setString(6, faction.getMotd());
        SqlSupport.setUuid(statement, 7, faction.getLeaderId());
        SqlSupport.setLocation(statement, 8, faction.getHome());
        SqlSupport.setInstant(statement, 14, faction.getCreatedAt());
        dialect().bindBoolean(statement, 15, faction.isOpen());
        statement.setDouble(16, faction.getPowerBoost());
        SqlSupport.setInstant(statement, 17, faction.getShieldUntil());
        statement.setInt(18, faction.getLevel());
        statement.setLong(19, faction.getExperience());
        SqlSupport.setMoney(statement, 20, faction.getTaxRate(), dialect());
        statement.setString(21, JsonSupport.writeStringMap(faction.getFlags()));
        statement.setLong(22, newVersion);
        SqlSupport.setUuid(statement, 23, faction.getId());
        statement.setLong(24, faction.getVersion());
    }

    private Faction read(final ResultSet resultSet) throws SQLException {
        final String name = resultSet.getString("name");
        final Location home = SqlSupport.getLocation(resultSet, "home_world", "home_x",
                "home_y", "home_z", "home_yaw", "home_pitch");
        final BigDecimal taxRate = SqlSupport.getMoney(resultSet, "tax_rate", dialect());
        return Faction.builder()
                .id(SqlSupport.getUuid(resultSet, "id"))
                .name(name)
                .tag(SqlSupport.getString(resultSet, "tag"))
                .description(SqlSupport.getString(resultSet, "description"))
                .color(SqlSupport.getString(resultSet, "color"))
                .motd(SqlSupport.getString(resultSet, "motd"))
                .leaderId(SqlSupport.getUuid(resultSet, "leader_id"))
                .home(home)
                .createdAt(SqlSupport.getInstant(resultSet, "created_at"))
                .open(dialect().readBoolean(resultSet, "open_flag"))
                .powerBoost(resultSet.getDouble("power_boost"))
                .shieldUntil(SqlSupport.getInstant(resultSet, "shield_until"))
                .level(resultSet.getInt("level"))
                .experience(resultSet.getLong("experience"))
                .taxRate(taxRate)
                .flags(JsonSupport.readStringMap(SqlSupport.getString(resultSet, "flags")))
                .version(resultSet.getLong("version"))
                .build();
    }

    private static String normalizeName(final String name) {
        return name == null ? "" : name.toLowerCase(Locale.ROOT);
    }

    private static void rollback(final java.sql.Connection connection) {
        try {
            connection.rollback();
        } catch (final SQLException ignored) {
            // Preserve the original failure.
        }
    }

    private static String placeholders(final int count) {
        final StringBuilder builder = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append('?');
        }
        return builder.toString();
    }
}

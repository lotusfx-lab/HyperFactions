package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.Location;
import me.lotusfx.hyperfactions.api.model.Warp;
import me.lotusfx.hyperfactions.api.storage.WarpRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * JDBC faction warp repository. Only password hashes are persisted.
 */
final class JdbcWarpRepository extends AbstractJdbcRepository implements WarpRepository {
    private static final String COLUMNS = "faction_id, name, world, x, y, z, yaw, pitch, "
            + "password_hash, cost, created_by, created_at";
    private static final List<String> INSERT_COLUMNS = SqlDialect.list(
            "faction_id", "name", "world", "x", "y", "z", "yaw", "pitch",
            "password_hash", "cost", "created_by", "created_at");

    private final String table;
    private final String selectSql;
    private final String upsertSql;

    JdbcWarpRepository(final Database database) {
        super(database);
        this.table = table("warps");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.upsertSql = dialect().upsert(table, INSERT_COLUMNS,
                SqlDialect.list("faction_id", "name"));
    }

    @Override
    public CompletableFuture<Optional<Warp>> find(final UUID factionId, final String name) {
        return async("find warp", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_id=? AND name=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                statement.setString(2, name);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? Optional.of(read(resultSet)) : Optional.<Warp>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<List<Warp>> findByFaction(final UUID factionId) {
        return async("find warps by faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_id=? ORDER BY name ASC")) {
                SqlSupport.setUuid(statement, 1, factionId);
                final List<Warp> warps = new ArrayList<Warp>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        warps.add(read(resultSet));
                    }
                }
                return warps;
            }
        });
    }

    @Override
    public CompletableFuture<Void> save(final Warp warp) {
        return async("save warp", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(upsertSql)) {
                SqlSupport.setUuid(statement, 1, warp.getFactionId());
                statement.setString(2, warp.getName());
                statement.setString(3, warp.getLocation().getWorld());
                statement.setDouble(4, warp.getLocation().getX());
                statement.setDouble(5, warp.getLocation().getY());
                statement.setDouble(6, warp.getLocation().getZ());
                statement.setFloat(7, warp.getLocation().getYaw());
                statement.setFloat(8, warp.getLocation().getPitch());
                SqlSupport.setNullableString(statement, 9, warp.getPasswordHash());
                SqlSupport.setMoney(statement, 10, warp.getCost(), dialect());
                SqlSupport.setUuid(statement, 11, warp.getCreatedBy());
                SqlSupport.setInstant(statement, 12, warp.getCreatedAt());
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Boolean> delete(final UUID factionId, final String name) {
        return async("delete warp", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE faction_id=? AND name=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                statement.setString(2, name);
                return Boolean.valueOf(statement.executeUpdate() > 0);
            }
        });
    }

    @Override
    public CompletableFuture<Void> deleteByFaction(final UUID factionId) {
        return async("delete warps by faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE faction_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    private Warp read(final ResultSet resultSet) throws SQLException {
        final String passwordHash = resultSet.getString("password_hash");
        final Location location = new Location(
                resultSet.getString("world"), resultSet.getDouble("x"), resultSet.getDouble("y"),
                resultSet.getDouble("z"), resultSet.getFloat("yaw"),
                resultSet.getFloat("pitch"));
        return Warp.builder()
                .factionId(SqlSupport.getUuid(resultSet, "faction_id"))
                .name(resultSet.getString("name"))
                .location(location)
                .passwordHash(passwordHash)
                .cost(SqlSupport.getMoney(resultSet, "cost", dialect()))
                .createdBy(SqlSupport.getUuid(resultSet, "created_by"))
                .createdAt(SqlSupport.getInstant(resultSet, "created_at"))
                .build();
    }
}

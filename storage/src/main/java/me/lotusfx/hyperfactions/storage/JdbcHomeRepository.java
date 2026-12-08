package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.FactionHome;
import me.lotusfx.hyperfactions.api.model.Location;
import me.lotusfx.hyperfactions.api.storage.HomeRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * JDBC named faction home repository.
 */
final class JdbcHomeRepository extends AbstractJdbcRepository implements HomeRepository {
    private static final String COLUMNS = "id, faction_id, name, world, x, y, z, yaw, pitch, "
            + "created_by, created_at";
    private static final List<String> INSERT_COLUMNS = SqlDialect.list(
            "id", "faction_id", "name", "world", "x", "y", "z", "yaw", "pitch",
            "created_by", "created_at");

    private final String table;
    private final String selectSql;
    private final String upsertSql;

    JdbcHomeRepository(final Database database) {
        super(database);
        this.table = table("homes");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.upsertSql = dialect().upsert(table, INSERT_COLUMNS, SqlDialect.list("id"));
    }

    @Override
    public CompletableFuture<List<FactionHome>> findByFaction(final UUID factionId) {
        return async("find homes by faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_id=? ORDER BY name ASC")) {
                SqlSupport.setUuid(statement, 1, factionId);
                final List<FactionHome> homes = new ArrayList<FactionHome>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        homes.add(read(resultSet));
                    }
                }
                return homes;
            }
        });
    }

    @Override
    public CompletableFuture<Void> save(final FactionHome home) {
        return async("save home", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(upsertSql)) {
                SqlSupport.setUuid(statement, 1, home.getId());
                SqlSupport.setUuid(statement, 2, home.getFactionId());
                statement.setString(3, home.getName());
                statement.setString(4, home.getLocation().getWorld());
                statement.setDouble(5, home.getLocation().getX());
                statement.setDouble(6, home.getLocation().getY());
                statement.setDouble(7, home.getLocation().getZ());
                statement.setFloat(8, home.getLocation().getYaw());
                statement.setFloat(9, home.getLocation().getPitch());
                SqlSupport.setUuid(statement, 10, home.getCreatedBy());
                SqlSupport.setInstant(statement, 11, home.getCreatedAt());
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Boolean> delete(final UUID homeId) {
        return async("delete home", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE id=?")) {
                SqlSupport.setUuid(statement, 1, homeId);
                return Boolean.valueOf(statement.executeUpdate() > 0);
            }
        });
    }

    @Override
    public CompletableFuture<Void> deleteByFaction(final UUID factionId) {
        return async("delete homes by faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE faction_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    private FactionHome read(final ResultSet resultSet) throws SQLException {
        final Location location = new Location(
                resultSet.getString("world"), resultSet.getDouble("x"), resultSet.getDouble("y"),
                resultSet.getDouble("z"), resultSet.getFloat("yaw"),
                resultSet.getFloat("pitch"));
        return new FactionHome(
                SqlSupport.getUuid(resultSet, "id"),
                SqlSupport.getUuid(resultSet, "faction_id"),
                resultSet.getString("name"),
                location,
                SqlSupport.getUuid(resultSet, "created_by"),
                SqlSupport.getInstant(resultSet, "created_at"));
    }
}

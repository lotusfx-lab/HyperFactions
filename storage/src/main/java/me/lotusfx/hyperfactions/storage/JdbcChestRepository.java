package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.FactionChest;
import me.lotusfx.hyperfactions.api.storage.ChestRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * JDBC faction chest repository. Item snapshots are stored as JSON, never as Java
 * serialized objects.
 */
final class JdbcChestRepository extends AbstractJdbcRepository implements ChestRepository {
    private static final String COLUMNS = "faction_id, chest_rows, items, updated_at, version";
    private static final List<String> INSERT_COLUMNS = SqlDialect.list(
            "faction_id", "chest_rows", "items", "updated_at", "version");

    private final String table;
    private final String selectSql;
    private final String upsertSql;

    JdbcChestRepository(final Database database) {
        super(database);
        this.table = table("faction_chests");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.upsertSql = dialect().upsert(table, INSERT_COLUMNS, SqlDialect.list("faction_id"));
    }

    @Override
    public CompletableFuture<Optional<FactionChest>> find(final UUID factionId) {
        return async("find faction chest", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(read(resultSet)) : Optional.<FactionChest>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<Void> save(final FactionChest chest) {
        return async("save faction chest", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(upsertSql)) {
                SqlSupport.setUuid(statement, 1, chest.getFactionId());
                statement.setInt(2, chest.getRows());
                statement.setString(3, JsonSupport.writeChest(chest));
                SqlSupport.setInstant(statement, 4, java.time.Instant.now());
                statement.setLong(5, 0L);
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Boolean> delete(final UUID factionId) {
        return async("delete faction chest", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE faction_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                return Boolean.valueOf(statement.executeUpdate() > 0);
            }
        });
    }

    private FactionChest read(final ResultSet resultSet) throws SQLException {
        final int rows = resultSet.getInt("chest_rows");
        final JsonSupport.ChestData data = JsonSupport.readChest(
                SqlSupport.getString(resultSet, "items"), rows);
        return FactionChest.builder()
                .factionId(SqlSupport.getUuid(resultSet, "faction_id"))
                .rows(data.getRows())
                .items(data.getItems())
                .updatedAt(SqlSupport.getInstant(resultSet, "updated_at"))
                .version(resultSet.getLong("version"))
                .build();
    }
}

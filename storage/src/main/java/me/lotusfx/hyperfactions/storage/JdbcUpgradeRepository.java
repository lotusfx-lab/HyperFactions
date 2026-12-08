package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.FactionUpgrade;
import me.lotusfx.hyperfactions.api.storage.UpgradeRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * JDBC faction upgrade level repository.
 */
final class JdbcUpgradeRepository extends AbstractJdbcRepository implements UpgradeRepository {
    private static final String COLUMNS = "faction_id, upgrade_id, level, purchased_at";
    private static final List<String> INSERT_COLUMNS = SqlDialect.list(
            "faction_id", "upgrade_id", "level", "purchased_at");

    private final String table;
    private final String selectSql;
    private final String upsertSql;

    JdbcUpgradeRepository(final Database database) {
        super(database);
        this.table = table("faction_upgrades");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.upsertSql = dialect().upsert(table, INSERT_COLUMNS,
                SqlDialect.list("faction_id", "upgrade_id"));
    }

    @Override
    public CompletableFuture<List<FactionUpgrade>> findByFaction(final UUID factionId) {
        return async("find upgrades by faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_id=? ORDER BY upgrade_id ASC")) {
                SqlSupport.setUuid(statement, 1, factionId);
                final List<FactionUpgrade> upgrades = new ArrayList<FactionUpgrade>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        upgrades.add(read(resultSet));
                    }
                }
                return upgrades;
            }
        });
    }

    @Override
    public CompletableFuture<Void> save(final FactionUpgrade upgrade) {
        return async("save upgrade", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(upsertSql)) {
                SqlSupport.setUuid(statement, 1, upgrade.getFactionId());
                statement.setString(2, upgrade.getUpgradeId());
                statement.setInt(3, upgrade.getLevel());
                SqlSupport.setInstant(statement, 4, upgrade.getPurchasedAt());
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Boolean> delete(final UUID factionId, final String upgradeId) {
        return async("delete upgrade", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE faction_id=? AND upgrade_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                statement.setString(2, upgradeId);
                return Boolean.valueOf(statement.executeUpdate() > 0);
            }
        });
    }

    @Override
    public CompletableFuture<Void> deleteByFaction(final UUID factionId) {
        return async("delete upgrades by faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE faction_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    private FactionUpgrade read(final ResultSet resultSet) throws SQLException {
        return new FactionUpgrade(
                SqlSupport.getUuid(resultSet, "faction_id"),
                resultSet.getString("upgrade_id"),
                resultSet.getInt("level"),
                SqlSupport.getInstant(resultSet, "purchased_at"));
    }
}

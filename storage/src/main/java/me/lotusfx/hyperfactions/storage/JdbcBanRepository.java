package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.FactionBan;
import me.lotusfx.hyperfactions.api.storage.BanRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * JDBC faction ban repository.
 */
final class JdbcBanRepository extends AbstractJdbcRepository implements BanRepository {
    private static final String COLUMNS =
            "faction_id, player_id, banned_by, reason, created_at, expires_at";
    private static final List<String> INSERT_COLUMNS = SqlDialect.list(
            "faction_id", "player_id", "banned_by", "reason", "created_at", "expires_at");

    private final String table;
    private final String selectSql;
    private final String upsertSql;

    JdbcBanRepository(final Database database) {
        super(database);
        this.table = table("bans");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.upsertSql = dialect().upsert(table, INSERT_COLUMNS,
                SqlDialect.list("faction_id", "player_id"));
    }

    @Override
    public CompletableFuture<Optional<FactionBan>> find(final UUID factionId, final UUID playerId) {
        return async("find ban", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_id=? AND player_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                SqlSupport.setUuid(statement, 2, playerId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(read(resultSet)) : Optional.<FactionBan>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<List<FactionBan>> findByFaction(final UUID factionId) {
        return async("find bans by faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_id=? ORDER BY created_at ASC")) {
                SqlSupport.setUuid(statement, 1, factionId);
                final List<FactionBan> bans = new ArrayList<FactionBan>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        bans.add(read(resultSet));
                    }
                }
                return bans;
            }
        });
    }

    @Override
    public CompletableFuture<Void> save(final FactionBan ban) {
        return async("save ban", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(upsertSql)) {
                SqlSupport.setUuid(statement, 1, ban.getFactionId());
                SqlSupport.setUuid(statement, 2, ban.getPlayerId());
                SqlSupport.setUuid(statement, 3, ban.getBannedBy());
                statement.setString(4, ban.getReason());
                SqlSupport.setInstant(statement, 5, ban.getCreatedAt());
                SqlSupport.setInstant(statement, 6, ban.getExpiresAt());
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Boolean> delete(final UUID factionId, final UUID playerId) {
        return async("delete ban", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE faction_id=? AND player_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                SqlSupport.setUuid(statement, 2, playerId);
                return Boolean.valueOf(statement.executeUpdate() > 0);
            }
        });
    }

    @Override
    public CompletableFuture<Void> deleteByFaction(final UUID factionId) {
        return async("delete bans by faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE faction_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Integer> deleteExpired(final Instant now) {
        return async("delete expired bans", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE expires_at IS NOT NULL AND expires_at <= ?")) {
                SqlSupport.setInstant(statement, 1, now);
                return Integer.valueOf(statement.executeUpdate());
            }
        });
    }

    private FactionBan read(final ResultSet resultSet) throws SQLException {
        return new FactionBan(
                SqlSupport.getUuid(resultSet, "faction_id"),
                SqlSupport.getUuid(resultSet, "player_id"),
                SqlSupport.getUuid(resultSet, "banned_by"),
                SqlSupport.getString(resultSet, "reason"),
                SqlSupport.getInstant(resultSet, "created_at"),
                SqlSupport.getInstant(resultSet, "expires_at"));
    }
}

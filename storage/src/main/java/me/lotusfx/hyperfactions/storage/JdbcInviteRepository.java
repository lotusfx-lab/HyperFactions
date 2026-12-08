package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.Invite;
import me.lotusfx.hyperfactions.api.storage.InviteRepository;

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
 * JDBC invitation repository. Expired rows are deleted in bulk by the scheduler.
 */
final class JdbcInviteRepository extends AbstractJdbcRepository implements InviteRepository {
    private static final String COLUMNS =
            "faction_id, player_id, invited_by, created_at, expires_at";
    private static final List<String> INSERT_COLUMNS = SqlDialect.list(
            "faction_id", "player_id", "invited_by", "created_at", "expires_at");

    private final String table;
    private final String selectSql;
    private final String upsertSql;

    JdbcInviteRepository(final Database database) {
        super(database);
        this.table = table("invites");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.upsertSql = dialect().upsert(table, INSERT_COLUMNS,
                SqlDialect.list("faction_id", "player_id"));
    }

    @Override
    public CompletableFuture<Optional<Invite>> find(final UUID factionId, final UUID playerId) {
        return async("find invite", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_id=? AND player_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                SqlSupport.setUuid(statement, 2, playerId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(read(resultSet)) : Optional.<Invite>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<List<Invite>> findByPlayer(final UUID playerId) {
        return async("find invites by player", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE player_id=? ORDER BY expires_at ASC")) {
                SqlSupport.setUuid(statement, 1, playerId);
                final List<Invite> invites = new ArrayList<Invite>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        invites.add(read(resultSet));
                    }
                }
                return invites;
            }
        });
    }

    @Override
    public CompletableFuture<List<Invite>> findByFaction(final UUID factionId) {
        return async("find invites by faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_id=? ORDER BY created_at ASC")) {
                SqlSupport.setUuid(statement, 1, factionId);
                final List<Invite> invites = new ArrayList<Invite>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        invites.add(read(resultSet));
                    }
                }
                return invites;
            }
        });
    }

    @Override
    public CompletableFuture<Void> save(final Invite invite) {
        return async("save invite", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(upsertSql)) {
                SqlSupport.setUuid(statement, 1, invite.getFactionId());
                SqlSupport.setUuid(statement, 2, invite.getPlayerId());
                SqlSupport.setUuid(statement, 3, invite.getInvitedBy());
                SqlSupport.setInstant(statement, 4, invite.getCreatedAt());
                SqlSupport.setInstant(statement, 5, invite.getExpiresAt());
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Boolean> delete(final UUID factionId, final UUID playerId) {
        return async("delete invite", connection -> {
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
        return async("delete invites by faction", connection -> {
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
        return async("delete expired invites", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE expires_at <= ?")) {
                SqlSupport.setInstant(statement, 1, now);
                return Integer.valueOf(statement.executeUpdate());
            }
        });
    }

    private Invite read(final ResultSet resultSet) throws SQLException {
        return new Invite(
                SqlSupport.getUuid(resultSet, "faction_id"),
                SqlSupport.getUuid(resultSet, "player_id"),
                SqlSupport.getUuid(resultSet, "invited_by"),
                SqlSupport.getInstant(resultSet, "created_at"),
                SqlSupport.getInstant(resultSet, "expires_at"));
    }
}

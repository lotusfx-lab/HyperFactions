package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRole;
import me.lotusfx.hyperfactions.api.storage.MemberRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * JDBC membership repository. The unique index on {@code player_id} keeps membership
 * exclusive even when multiple servers write concurrently.
 */
final class JdbcMemberRepository extends AbstractJdbcRepository implements MemberRepository {
    private static final String COLUMNS = "faction_id, player_id, last_known_name, role, "
            + "joined_at, last_seen, power, kills, deaths, quest_points";
    private static final List<String> INSERT_COLUMNS = SqlDialect.list(
            "faction_id", "player_id", "last_known_name", "role", "joined_at", "last_seen",
            "power", "kills", "deaths", "quest_points");

    private final String table;
    private final String selectSql;
    private final String upsertSql;

    JdbcMemberRepository(final Database database) {
        super(database);
        this.table = table("members");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.upsertSql = dialect().upsert(table, INSERT_COLUMNS,
                SqlDialect.list("player_id"));
    }

    @Override
    public CompletableFuture<Optional<FactionMember>> findByPlayer(final UUID playerId) {
        return async("find member by player", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE player_id=?")) {
                SqlSupport.setUuid(statement, 1, playerId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(read(resultSet)) : Optional.<FactionMember>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<Optional<FactionMember>> find(final UUID factionId,
                                                           final UUID playerId) {
        return async("find member", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_id=? AND player_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                SqlSupport.setUuid(statement, 2, playerId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(read(resultSet)) : Optional.<FactionMember>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<List<FactionMember>> findByFaction(final UUID factionId) {
        return async("find members by faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_id=? ORDER BY joined_at ASC")) {
                SqlSupport.setUuid(statement, 1, factionId);
                final List<FactionMember> members = new ArrayList<FactionMember>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        members.add(read(resultSet));
                    }
                }
                return members;
            }
        });
    }

    @Override
    public CompletableFuture<List<FactionMember>> findAll() {
        return async("find all members", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " ORDER BY faction_id ASC, joined_at ASC");
                 ResultSet resultSet = statement.executeQuery()) {
                final List<FactionMember> members = new ArrayList<FactionMember>();
                while (resultSet.next()) {
                    members.add(read(resultSet));
                }
                return members;
            }
        });
    }

    @Override
    public CompletableFuture<Void> save(final FactionMember member) {
        return async("save member", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(upsertSql)) {
                SqlSupport.setUuid(statement, 1, member.getFactionId());
                SqlSupport.setUuid(statement, 2, member.getPlayerId());
                statement.setString(3, member.getLastKnownName());
                statement.setString(4, member.getRole().name());
                SqlSupport.setInstant(statement, 5, member.getJoinedAt());
                SqlSupport.setInstant(statement, 6, member.getLastSeen());
                statement.setDouble(7, member.getPower());
                statement.setInt(8, member.getKills());
                statement.setInt(9, member.getDeaths());
                statement.setLong(10, member.getQuestPoints());
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Boolean> delete(final UUID factionId, final UUID playerId) {
        return async("delete member", connection -> {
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
        return async("delete members by faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE faction_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Long> countByFaction(final UUID factionId) {
        return async("count members", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM " + table + " WHERE faction_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return Long.valueOf(resultSet.next() ? resultSet.getLong(1) : 0L);
                }
            }
        });
    }

    private FactionMember read(final ResultSet resultSet) throws SQLException {
        return FactionMember.builder()
                .factionId(SqlSupport.getUuid(resultSet, "faction_id"))
                .playerId(SqlSupport.getUuid(resultSet, "player_id"))
                .lastKnownName(SqlSupport.getString(resultSet, "last_known_name"))
                .role(SqlSupport.enumValue(FactionRole.class, resultSet.getString("role"),
                        FactionRole.MEMBER))
                .joinedAt(SqlSupport.getInstant(resultSet, "joined_at"))
                .lastSeen(SqlSupport.getInstant(resultSet, "last_seen"))
                .power(resultSet.getDouble("power"))
                .kills(resultSet.getInt("kills"))
                .deaths(resultSet.getInt("deaths"))
                .questPoints(resultSet.getLong("quest_points"))
                .build();
    }
}

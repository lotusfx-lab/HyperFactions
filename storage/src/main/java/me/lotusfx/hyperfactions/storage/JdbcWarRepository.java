package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.War;
import me.lotusfx.hyperfactions.api.model.WarState;
import me.lotusfx.hyperfactions.api.storage.WarRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * JDBC war repository.
 */
final class JdbcWarRepository extends AbstractJdbcRepository implements WarRepository {
    private static final String COLUMNS = "id, attacker_id, defender_id, state, started_at, "
            + "ends_at, attacker_score, defender_score, winner_id, reason";
    private static final List<String> INSERT_COLUMNS = SqlDialect.list(
            "id", "attacker_id", "defender_id", "state", "started_at", "ends_at",
            "attacker_score", "defender_score", "winner_id", "reason");

    private final String table;
    private final String selectSql;
    private final String upsertSql;

    JdbcWarRepository(final Database database) {
        super(database);
        this.table = table("wars");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.upsertSql = dialect().upsert(table, INSERT_COLUMNS, SqlDialect.list("id"));
    }

    @Override
    public CompletableFuture<Optional<War>> findById(final UUID id) {
        return async("find war", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE id=?")) {
                SqlSupport.setUuid(statement, 1, id);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? Optional.of(read(resultSet)) : Optional.<War>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<Optional<War>> findActiveBetween(final UUID firstFactionId,
                                                              final UUID secondFactionId) {
        return async("find active war", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE ((attacker_id=? AND defender_id=?) OR "
                            + "(attacker_id=? AND defender_id=?)) "
                            + "AND state IN ('DECLARED', 'ACTIVE') "
                            + "ORDER BY started_at DESC LIMIT 1")) {
                SqlSupport.setUuid(statement, 1, firstFactionId);
                SqlSupport.setUuid(statement, 2, secondFactionId);
                SqlSupport.setUuid(statement, 3, secondFactionId);
                SqlSupport.setUuid(statement, 4, firstFactionId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next() ? Optional.of(read(resultSet)) : Optional.<War>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<List<War>> findByState(final WarState state) {
        return async("find wars by state", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE state=? ORDER BY started_at DESC")) {
                statement.setString(1, state.name());
                final List<War> wars = new ArrayList<War>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        wars.add(read(resultSet));
                    }
                }
                return wars;
            }
        });
    }

    @Override
    public CompletableFuture<List<War>> findByFaction(final UUID factionId) {
        return async("find wars by faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE attacker_id=? OR defender_id=? "
                            + "ORDER BY started_at DESC")) {
                SqlSupport.setUuid(statement, 1, factionId);
                SqlSupport.setUuid(statement, 2, factionId);
                final List<War> wars = new ArrayList<War>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        wars.add(read(resultSet));
                    }
                }
                return wars;
            }
        });
    }

    @Override
    public CompletableFuture<List<War>> findAll() {
        return async("find all wars", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " ORDER BY started_at DESC");
                 ResultSet resultSet = statement.executeQuery()) {
                final List<War> wars = new ArrayList<War>();
                while (resultSet.next()) {
                    wars.add(read(resultSet));
                }
                return wars;
            }
        });
    }

    @Override
    public CompletableFuture<Void> save(final War war) {
        return async("save war", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(upsertSql)) {
                SqlSupport.setUuid(statement, 1, war.getId());
                SqlSupport.setUuid(statement, 2, war.getAttackerId());
                SqlSupport.setUuid(statement, 3, war.getDefenderId());
                statement.setString(4, war.getState().name());
                SqlSupport.setInstant(statement, 5, war.getStartedAt());
                SqlSupport.setInstant(statement, 6, war.getEndsAt());
                statement.setInt(7, war.getAttackerScore());
                statement.setInt(8, war.getDefenderScore());
                SqlSupport.setUuid(statement, 9, war.getWinnerId());
                statement.setString(10, war.getReason());
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Boolean> delete(final UUID id) {
        return async("delete war", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE id=?")) {
                SqlSupport.setUuid(statement, 1, id);
                return Boolean.valueOf(statement.executeUpdate() > 0);
            }
        });
    }

    private War read(final ResultSet resultSet) throws SQLException {
        return War.builder()
                .id(SqlSupport.getUuid(resultSet, "id"))
                .attackerId(SqlSupport.getUuid(resultSet, "attacker_id"))
                .defenderId(SqlSupport.getUuid(resultSet, "defender_id"))
                .state(SqlSupport.enumValue(WarState.class, resultSet.getString("state"),
                        WarState.DECLARED))
                .startedAt(SqlSupport.getInstant(resultSet, "started_at"))
                .endsAt(SqlSupport.getInstant(resultSet, "ends_at"))
                .attackerScore(resultSet.getInt("attacker_score"))
                .defenderScore(resultSet.getInt("defender_score"))
                .winnerId(SqlSupport.getUuid(resultSet, "winner_id"))
                .reason(SqlSupport.getString(resultSet, "reason"))
                .build();
    }
}

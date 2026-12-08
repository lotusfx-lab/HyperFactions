package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.ChunkKey;
import me.lotusfx.hyperfactions.api.model.Siege;
import me.lotusfx.hyperfactions.api.model.SiegeState;
import me.lotusfx.hyperfactions.api.storage.SiegeRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * JDBC siege repository.
 */
final class JdbcSiegeRepository extends AbstractJdbcRepository implements SiegeRepository {
    private static final String COLUMNS = "id, war_id, attacker_id, defender_id, world, "
            + "chunk_x, chunk_z, state, started_at, ends_at, progress";
    private static final List<String> INSERT_COLUMNS = SqlDialect.list(
            "id", "war_id", "attacker_id", "defender_id", "world", "chunk_x", "chunk_z",
            "state", "started_at", "ends_at", "progress");

    private final String table;
    private final String selectSql;
    private final String upsertSql;

    JdbcSiegeRepository(final Database database) {
        super(database);
        this.table = table("sieges");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.upsertSql = dialect().upsert(table, INSERT_COLUMNS, SqlDialect.list("id"));
    }

    @Override
    public CompletableFuture<Optional<Siege>> findById(final UUID id) {
        return async("find siege", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE id=?")) {
                SqlSupport.setUuid(statement, 1, id);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(read(resultSet)) : Optional.<Siege>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<Optional<Siege>> findActiveAtClaim(final ChunkKey key) {
        return async("find active siege at claim", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE world=? AND chunk_x=? AND chunk_z=? AND state='ACTIVE' "
                            + "ORDER BY started_at DESC LIMIT 1")) {
                statement.setString(1, key.getWorld());
                statement.setInt(2, key.getX());
                statement.setInt(3, key.getZ());
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(read(resultSet)) : Optional.<Siege>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<List<Siege>> findByWar(final UUID warId) {
        return async("find sieges by war", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE war_id=? ORDER BY started_at DESC")) {
                SqlSupport.setUuid(statement, 1, warId);
                final List<Siege> sieges = new ArrayList<Siege>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        sieges.add(read(resultSet));
                    }
                }
                return sieges;
            }
        });
    }

    @Override
    public CompletableFuture<List<Siege>> findByState(final SiegeState state) {
        return async("find sieges by state", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE state=? ORDER BY started_at DESC")) {
                statement.setString(1, state.name());
                final List<Siege> sieges = new ArrayList<Siege>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        sieges.add(read(resultSet));
                    }
                }
                return sieges;
            }
        });
    }

    @Override
    public CompletableFuture<List<Siege>> findAll() {
        return async("find all sieges", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " ORDER BY started_at DESC");
                 ResultSet resultSet = statement.executeQuery()) {
                final List<Siege> sieges = new ArrayList<Siege>();
                while (resultSet.next()) {
                    sieges.add(read(resultSet));
                }
                return sieges;
            }
        });
    }

    @Override
    public CompletableFuture<Void> save(final Siege siege) {
        return async("save siege", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(upsertSql)) {
                SqlSupport.setUuid(statement, 1, siege.getId());
                SqlSupport.setUuid(statement, 2, siege.getWarId());
                SqlSupport.setUuid(statement, 3, siege.getAttackerId());
                SqlSupport.setUuid(statement, 4, siege.getDefenderId());
                statement.setString(5, siege.getClaim().getWorld());
                statement.setInt(6, siege.getClaim().getX());
                statement.setInt(7, siege.getClaim().getZ());
                statement.setString(8, siege.getState().name());
                SqlSupport.setInstant(statement, 9, siege.getStartedAt());
                SqlSupport.setInstant(statement, 10, siege.getEndsAt());
                statement.setDouble(11, siege.getProgress());
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Boolean> delete(final UUID id) {
        return async("delete siege", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE id=?")) {
                SqlSupport.setUuid(statement, 1, id);
                return Boolean.valueOf(statement.executeUpdate() > 0);
            }
        });
    }

    private Siege read(final ResultSet resultSet) throws SQLException {
        final ChunkKey claim = new ChunkKey(resultSet.getString("world"),
                resultSet.getInt("chunk_x"), resultSet.getInt("chunk_z"));
        return Siege.builder()
                .id(SqlSupport.getUuid(resultSet, "id"))
                .warId(SqlSupport.getUuid(resultSet, "war_id"))
                .attackerId(SqlSupport.getUuid(resultSet, "attacker_id"))
                .defenderId(SqlSupport.getUuid(resultSet, "defender_id"))
                .claim(claim)
                .state(SqlSupport.enumValue(SiegeState.class, resultSet.getString("state"),
                        SiegeState.ACTIVE))
                .startedAt(SqlSupport.getInstant(resultSet, "started_at"))
                .endsAt(SqlSupport.getInstant(resultSet, "ends_at"))
                .progress(resultSet.getDouble("progress"))
                .build();
    }
}

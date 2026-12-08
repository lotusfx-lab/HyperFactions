package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.QuestProgress;
import me.lotusfx.hyperfactions.api.model.QuestState;
import me.lotusfx.hyperfactions.api.storage.QuestProgressRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * JDBC quest progress repository. Objective counters are stored as a JSON object.
 */
final class JdbcQuestProgressRepository extends AbstractJdbcRepository
        implements QuestProgressRepository {
    private static final String COLUMNS = "owner_id, quest_id, state, objectives, started_at, "
            + "completed_at, claimed_at";
    private static final List<String> INSERT_COLUMNS = SqlDialect.list(
            "owner_id", "quest_id", "state", "objectives", "started_at", "completed_at",
            "claimed_at");

    private final String table;
    private final String selectSql;
    private final String upsertSql;

    JdbcQuestProgressRepository(final Database database) {
        super(database);
        this.table = table("quest_progress");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.upsertSql = dialect().upsert(table, INSERT_COLUMNS,
                SqlDialect.list("owner_id", "quest_id"));
    }

    @Override
    public CompletableFuture<Optional<QuestProgress>> find(final UUID ownerId,
                                                           final String questId) {
        return async("find quest progress", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE owner_id=? AND quest_id=?")) {
                SqlSupport.setUuid(statement, 1, ownerId);
                statement.setString(2, questId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(read(resultSet)) : Optional.<QuestProgress>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<List<QuestProgress>> findByOwner(final UUID ownerId) {
        return async("find quest progress by owner", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE owner_id=? ORDER BY quest_id ASC")) {
                SqlSupport.setUuid(statement, 1, ownerId);
                final List<QuestProgress> progress = new ArrayList<QuestProgress>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        progress.add(read(resultSet));
                    }
                }
                return progress;
            }
        });
    }

    @Override
    public CompletableFuture<Void> save(final QuestProgress progress) {
        return async("save quest progress", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(upsertSql)) {
                SqlSupport.setUuid(statement, 1, progress.getOwnerId());
                statement.setString(2, progress.getQuestId());
                statement.setString(3, progress.getState().name());
                statement.setString(4, JsonSupport.writeObjectives(progress.getObjectives()));
                SqlSupport.setInstant(statement, 5, progress.getStartedAt());
                SqlSupport.setInstant(statement, 6, progress.getCompletedAt());
                SqlSupport.setInstant(statement, 7, progress.getClaimedAt());
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Boolean> delete(final UUID ownerId, final String questId) {
        return async("delete quest progress", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE owner_id=? AND quest_id=?")) {
                SqlSupport.setUuid(statement, 1, ownerId);
                statement.setString(2, questId);
                return Boolean.valueOf(statement.executeUpdate() > 0);
            }
        });
    }

    @Override
    public CompletableFuture<Void> deleteByOwner(final UUID ownerId) {
        return async("delete quest progress by owner", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE owner_id=?")) {
                SqlSupport.setUuid(statement, 1, ownerId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Long> countClaimed(final UUID ownerId) {
        return async("count claimed quests", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM " + table + " WHERE owner_id=? AND state='CLAIMED'")) {
                SqlSupport.setUuid(statement, 1, ownerId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return Long.valueOf(resultSet.next() ? resultSet.getLong(1) : 0L);
                }
            }
        });
    }

    private QuestProgress read(final ResultSet resultSet) throws SQLException {
        return QuestProgress.builder()
                .ownerId(SqlSupport.getUuid(resultSet, "owner_id"))
                .questId(resultSet.getString("quest_id"))
                .state(SqlSupport.enumValue(QuestState.class, resultSet.getString("state"),
                        QuestState.ACTIVE))
                .objectives(JsonSupport.readObjectives(
                        SqlSupport.getString(resultSet, "objectives")))
                .startedAt(SqlSupport.getInstant(resultSet, "started_at"))
                .completedAt(SqlSupport.getInstant(resultSet, "completed_at"))
                .claimedAt(SqlSupport.getInstant(resultSet, "claimed_at"))
                .build();
    }
}

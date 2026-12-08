package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.ChatChannel;
import me.lotusfx.hyperfactions.api.model.PlayerSettings;
import me.lotusfx.hyperfactions.api.storage.PlayerSettingsRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * JDBC player preference repository.
 */
final class JdbcPlayerSettingsRepository extends AbstractJdbcRepository
        implements PlayerSettingsRepository {
    private static final String COLUMNS = "player_id, language, map_enabled, chat_channel, "
            + "claim_notifications, quest_notifications, spy, updated_at";
    private static final List<String> INSERT_COLUMNS = SqlDialect.list(
            "player_id", "language", "map_enabled", "chat_channel", "claim_notifications",
            "quest_notifications", "spy", "updated_at");

    private final String table;
    private final String selectSql;
    private final String upsertSql;

    JdbcPlayerSettingsRepository(final Database database) {
        super(database);
        this.table = table("player_settings");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.upsertSql = dialect().upsert(table, INSERT_COLUMNS, SqlDialect.list("player_id"));
    }

    @Override
    public CompletableFuture<Optional<PlayerSettings>> find(final UUID playerId) {
        return async("find player settings", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE player_id=?")) {
                SqlSupport.setUuid(statement, 1, playerId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(read(resultSet)) : Optional.<PlayerSettings>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<Void> save(final PlayerSettings settings) {
        return async("save player settings", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(upsertSql)) {
                SqlSupport.setUuid(statement, 1, settings.getPlayerId());
                statement.setString(2, settings.getLanguage());
                dialect().bindBoolean(statement, 3, settings.isMapEnabled());
                statement.setString(4, settings.getChatChannel().name());
                dialect().bindBoolean(statement, 5, settings.isClaimNotifications());
                dialect().bindBoolean(statement, 6, settings.isQuestNotifications());
                dialect().bindBoolean(statement, 7, settings.isSpy());
                SqlSupport.setInstant(statement, 8, settings.getUpdatedAt());
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Boolean> delete(final UUID playerId) {
        return async("delete player settings", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE player_id=?")) {
                SqlSupport.setUuid(statement, 1, playerId);
                return Boolean.valueOf(statement.executeUpdate() > 0);
            }
        });
    }

    private PlayerSettings read(final ResultSet resultSet) throws SQLException {
        return PlayerSettings.builder()
                .playerId(SqlSupport.getUuid(resultSet, "player_id"))
                .language(SqlSupport.getString(resultSet, "language"))
                .mapEnabled(dialect().readBoolean(resultSet, "map_enabled"))
                .chatChannel(SqlSupport.enumValue(ChatChannel.class,
                        resultSet.getString("chat_channel"), ChatChannel.GLOBAL))
                .claimNotifications(dialect().readBoolean(resultSet, "claim_notifications"))
                .questNotifications(dialect().readBoolean(resultSet, "quest_notifications"))
                .spy(dialect().readBoolean(resultSet, "spy"))
                .updatedAt(SqlSupport.getInstant(resultSet, "updated_at"))
                .build();
    }
}

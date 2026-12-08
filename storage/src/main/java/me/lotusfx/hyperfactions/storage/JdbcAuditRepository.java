package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.AuditEntry;
import me.lotusfx.hyperfactions.api.storage.AuditRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * JDBC audit log repository. Newest rows come first.
 */
final class JdbcAuditRepository extends AbstractJdbcRepository implements AuditRepository {
    private static final String COLUMNS = "id, actor_id, action, target, details, created_at";

    private final String table;
    private final String insertSql;
    private final String selectSql;

    JdbcAuditRepository(final Database database) {
        super(database);
        this.table = table("audit_log");
        this.insertSql = "INSERT INTO " + table
                + " (actor_id, action, target, details, created_at) VALUES (?, ?, ?, ?, ?)";
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
    }

    @Override
    public CompletableFuture<Long> append(final AuditEntry entry) {
        return async("append audit entry", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(insertSql,
                    Statement.RETURN_GENERATED_KEYS)) {
                SqlSupport.setUuid(statement, 1, entry.getActorId());
                statement.setString(2, entry.getAction());
                statement.setString(3, entry.getTarget());
                statement.setString(4, entry.getDetails());
                SqlSupport.setInstant(statement, 5, entry.getCreatedAt());
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        final long generated = keys.getLong(1);
                        if (!keys.wasNull()) {
                            return Long.valueOf(generated);
                        }
                    }
                } catch (final SQLException ignored) {
                    // Some drivers do not expose generated keys; use a stable fallback.
                }
            }
            return Long.valueOf(fallbackId());
        });
    }

    @Override
    public CompletableFuture<List<AuditEntry>> findRecent(final int limit) {
        return async("find recent audit entries", connection -> {
            final List<AuditEntry> entries = new ArrayList<AuditEntry>();
            if (limit <= 0) {
                return entries;
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " ORDER BY created_at DESC, id DESC"
                            + dialect().limitClause())) {
                statement.setInt(1, limit);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        entries.add(read(resultSet));
                    }
                }
            }
            return entries;
        });
    }

    @Override
    public CompletableFuture<List<AuditEntry>> findForTarget(final String target,
                                                             final int limit) {
        return async("find audit entries for target", connection -> {
            final List<AuditEntry> entries = new ArrayList<AuditEntry>();
            if (limit <= 0) {
                return entries;
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE target=? ORDER BY created_at DESC, id DESC"
                            + dialect().limitClause())) {
                statement.setString(1, target);
                statement.setInt(2, limit);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        entries.add(read(resultSet));
                    }
                }
            }
            return entries;
        });
    }

    private AuditEntry read(final ResultSet resultSet) throws SQLException {
        return new AuditEntry(
                resultSet.getLong("id"),
                SqlSupport.getUuid(resultSet, "actor_id"),
                resultSet.getString("action"),
                SqlSupport.getString(resultSet, "target"),
                SqlSupport.getString(resultSet, "details"),
                SqlSupport.getInstant(resultSet, "created_at"));
    }

    private static long fallbackId() {
        long id = (System.currentTimeMillis() << 20)
                ^ (UUID.randomUUID().getMostSignificantBits() & 0xFFFFFL);
        return id & Long.MAX_VALUE;
    }
}

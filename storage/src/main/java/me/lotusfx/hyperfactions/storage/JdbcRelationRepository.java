package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.FactionRelation;
import me.lotusfx.hyperfactions.api.model.RelationEntry;
import me.lotusfx.hyperfactions.api.storage.RelationRepository;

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
 * JDBC relation repository. One row is stored per faction pair with lexicographically
 * normalized ids; lookups translate the pair back into the requested direction.
 */
final class JdbcRelationRepository extends AbstractJdbcRepository implements RelationRepository {
    private static final String COLUMNS = "faction_a, faction_b, relation, since";
    private static final List<String> INSERT_COLUMNS = SqlDialect.list(
            "faction_a", "faction_b", "relation", "since");

    private final String table;
    private final String selectSql;
    private final String upsertSql;

    JdbcRelationRepository(final Database database) {
        super(database);
        this.table = table("relations");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.upsertSql = dialect().upsert(table, INSERT_COLUMNS,
                SqlDialect.list("faction_a", "faction_b"));
    }

    @Override
    public CompletableFuture<Optional<FactionRelation>> find(final UUID factionId,
                                                             final UUID otherFactionId) {
        return async("find relation", connection -> {
            final String[] pair = normalize(factionId, otherFactionId);
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_a=? AND faction_b=?")) {
                statement.setString(1, pair[0]);
                statement.setString(2, pair[1]);
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        return Optional.<FactionRelation>empty();
                    }
                    return Optional.of(SqlSupport.enumValue(FactionRelation.class,
                            resultSet.getString("relation"), FactionRelation.NEUTRAL));
                }
            }
        });
    }

    @Override
    public CompletableFuture<List<RelationEntry>> findAllFor(final UUID factionId) {
        return async("find relations for faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_a=? OR faction_b=? ORDER BY since ASC")) {
                final String id = factionId.toString();
                statement.setString(1, id);
                statement.setString(2, id);
                final List<RelationEntry> entries = new ArrayList<RelationEntry>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        final String first = resultSet.getString("faction_a");
                        final String second = resultSet.getString("faction_b");
                        final UUID other = UUID.fromString(
                                first.equals(id) ? second : first);
                        entries.add(new RelationEntry(factionId, other,
                                relation(resultSet), SqlSupport.getInstant(resultSet, "since")));
                    }
                }
                return entries;
            }
        });
    }

    @Override
    public CompletableFuture<List<RelationEntry>> findAll() {
        return async("find all relations", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " ORDER BY faction_a ASC, faction_b ASC");
                 ResultSet resultSet = statement.executeQuery()) {
                final List<RelationEntry> entries = new ArrayList<RelationEntry>();
                while (resultSet.next()) {
                    entries.add(new RelationEntry(
                            UUID.fromString(resultSet.getString("faction_a")),
                            UUID.fromString(resultSet.getString("faction_b")),
                            relation(resultSet), SqlSupport.getInstant(resultSet, "since")));
                }
                return entries;
            }
        });
    }

    @Override
    public CompletableFuture<Void> set(final UUID factionId, final UUID otherFactionId,
                                       final FactionRelation relation) {
        return async("set relation", connection -> {
            final String[] pair = normalize(factionId, otherFactionId);
            try (PreparedStatement statement = connection.prepareStatement(upsertSql)) {
                statement.setString(1, pair[0]);
                statement.setString(2, pair[1]);
                statement.setString(3, relation.name());
                SqlSupport.setInstant(statement, 4, Instant.now());
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Void> remove(final UUID factionId, final UUID otherFactionId) {
        return async("remove relation", connection -> {
            final String[] pair = normalize(factionId, otherFactionId);
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE faction_a=? AND faction_b=?")) {
                statement.setString(1, pair[0]);
                statement.setString(2, pair[1]);
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Void> deleteByFaction(final UUID factionId) {
        return async("delete relations for faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE faction_a=? OR faction_b=?")) {
                final String id = factionId.toString();
                statement.setString(1, id);
                statement.setString(2, id);
                statement.executeUpdate();
            }
            return null;
        });
    }

    private static FactionRelation relation(final ResultSet resultSet) throws SQLException {
        return SqlSupport.enumValue(FactionRelation.class, resultSet.getString("relation"),
                FactionRelation.NEUTRAL);
    }

    private static String[] normalize(final UUID first, final UUID second) {
        final String a = first.toString();
        final String b = second.toString();
        return a.compareTo(b) <= 0 ? new String[]{a, b} : new String[]{b, a};
    }
}

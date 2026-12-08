package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.Claim;
import me.lotusfx.hyperfactions.api.model.ClaimFlag;
import me.lotusfx.hyperfactions.api.model.ChunkKey;
import me.lotusfx.hyperfactions.api.model.FlagState;
import me.lotusfx.hyperfactions.api.storage.ClaimRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * JDBC claim repository. The composite primary key is the final duplicate-claim guard.
 */
final class JdbcClaimRepository extends AbstractJdbcRepository implements ClaimRepository {
    private static final String COLUMNS =
            "world, chunk_x, chunk_z, faction_id, claimed_by, claimed_at, flags";

    private final String table;
    private final String selectSql;
    private final String insertSql;
    private final String updateSql;

    JdbcClaimRepository(final Database database) {
        super(database);
        this.table = table("claims");
        this.selectSql = "SELECT " + COLUMNS + " FROM " + table;
        this.insertSql = "INSERT INTO " + table + " (" + COLUMNS
                + ") VALUES (?, ?, ?, ?, ?, ?, ?)";
        this.updateSql = "UPDATE " + table + " SET faction_id=?, claimed_by=?, claimed_at=?, "
                + "flags=? WHERE world=? AND chunk_x=? AND chunk_z=?";
    }

    @Override
    public CompletableFuture<Optional<Claim>> find(final ChunkKey key) {
        return async("find claim", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE world=? AND chunk_x=? AND chunk_z=?")) {
                bindKey(statement, 1, key);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return resultSet.next()
                            ? Optional.of(read(resultSet)) : Optional.<Claim>empty();
                }
            }
        });
    }

    @Override
    public CompletableFuture<List<Claim>> findByFaction(final UUID factionId) {
        return async("find claims by faction", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " WHERE faction_id=? ORDER BY world ASC, chunk_x ASC, chunk_z ASC")) {
                SqlSupport.setUuid(statement, 1, factionId);
                final List<Claim> claims = new ArrayList<Claim>();
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        claims.add(read(resultSet));
                    }
                }
                return claims;
            }
        });
    }

    @Override
    public CompletableFuture<List<Claim>> findAll() {
        return async("find all claims", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    selectSql + " ORDER BY world ASC, chunk_x ASC, chunk_z ASC");
                 ResultSet resultSet = statement.executeQuery()) {
                final List<Claim> claims = new ArrayList<Claim>();
                while (resultSet.next()) {
                    claims.add(read(resultSet));
                }
                return claims;
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> claim(final Claim claim) {
        return async("claim chunk", connection -> {
            final boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
                bindInsert(statement, claim);
                statement.executeUpdate();
                connection.commit();
                return Boolean.TRUE;
            } catch (final SQLException exception) {
                rollback(connection);
                if (SqlDialect.isDuplicateKey(exception)) {
                    return Boolean.FALSE;
                }
                throw exception;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> update(final Claim claim) {
        return async("update claim", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(updateSql)) {
                SqlSupport.setUuid(statement, 1, claim.getFactionId());
                SqlSupport.setUuid(statement, 2, claim.getClaimedBy());
                SqlSupport.setInstant(statement, 3, claim.getClaimedAt());
                statement.setString(4, JsonSupport.writeClaimFlags(claim.getFlags()));
                bindKey(statement, 5, claim.getKey());
                return Boolean.valueOf(statement.executeUpdate() > 0);
            }
        });
    }

    @Override
    public CompletableFuture<Boolean> unclaim(final ChunkKey key) {
        return async("unclaim chunk", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE world=? AND chunk_x=? AND chunk_z=?")) {
                bindKey(statement, 1, key);
                return Boolean.valueOf(statement.executeUpdate() > 0);
            }
        });
    }

    @Override
    public CompletableFuture<Integer> unclaimAll(final UUID factionId) {
        return async("unclaim all faction chunks", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM " + table + " WHERE faction_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                return Integer.valueOf(statement.executeUpdate());
            }
        });
    }

    @Override
    public CompletableFuture<Long> countByFaction(final UUID factionId) {
        return async("count faction claims", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM " + table + " WHERE faction_id=?")) {
                SqlSupport.setUuid(statement, 1, factionId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    return Long.valueOf(resultSet.next() ? resultSet.getLong(1) : 0L);
                }
            }
        });
    }

    @Override
    public CompletableFuture<Long> count() {
        return async("count claims", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM " + table);
                 ResultSet resultSet = statement.executeQuery()) {
                return Long.valueOf(resultSet.next() ? resultSet.getLong(1) : 0L);
            }
        });
    }

    private void bindInsert(final PreparedStatement statement, final Claim claim)
            throws SQLException {
        statement.setString(1, claim.getKey().getWorld());
        statement.setInt(2, claim.getKey().getX());
        statement.setInt(3, claim.getKey().getZ());
        SqlSupport.setUuid(statement, 4, claim.getFactionId());
        SqlSupport.setUuid(statement, 5, claim.getClaimedBy());
        SqlSupport.setInstant(statement, 6, claim.getClaimedAt());
        statement.setString(7, JsonSupport.writeClaimFlags(claim.getFlags()));
    }

    private static void bindKey(final PreparedStatement statement, final int index,
                                final ChunkKey key) throws SQLException {
        statement.setString(index, key.getWorld());
        statement.setInt(index + 1, key.getX());
        statement.setInt(index + 2, key.getZ());
    }

    private Claim read(final ResultSet resultSet) throws SQLException {
        final ChunkKey key = new ChunkKey(resultSet.getString("world"),
                resultSet.getInt("chunk_x"), resultSet.getInt("chunk_z"));
        final Map<ClaimFlag, FlagState> flags =
                JsonSupport.readClaimFlags(SqlSupport.getString(resultSet, "flags"));
        return Claim.builder()
                .key(key)
                .factionId(SqlSupport.getUuid(resultSet, "faction_id"))
                .claimedBy(SqlSupport.getUuid(resultSet, "claimed_by"))
                .claimedAt(SqlSupport.getInstant(resultSet, "claimed_at"))
                .flags(flags)
                .build();
    }

    private static void rollback(final Connection connection) {
        try {
            connection.rollback();
        } catch (final SQLException ignored) {
            // Preserve the original failure.
        }
    }
}

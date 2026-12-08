package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.FactionBan;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for faction bans.
 */
public interface BanRepository {
    CompletableFuture<Optional<FactionBan>> find(UUID factionId, UUID playerId);

    CompletableFuture<List<FactionBan>> findByFaction(UUID factionId);

    CompletableFuture<Void> save(FactionBan ban);

    CompletableFuture<Boolean> delete(UUID factionId, UUID playerId);

    CompletableFuture<Void> deleteByFaction(UUID factionId);

    CompletableFuture<Integer> deleteExpired(Instant now);
}

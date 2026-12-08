package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.Siege;
import me.lotusfx.hyperfactions.api.model.SiegeState;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for sieges.
 */
public interface SiegeRepository {
    CompletableFuture<Optional<Siege>> findById(UUID id);

    CompletableFuture<Optional<Siege>> findActiveAtClaim(me.lotusfx.hyperfactions.api.model.ChunkKey key);

    CompletableFuture<List<Siege>> findByWar(UUID warId);

    CompletableFuture<List<Siege>> findByState(SiegeState state);

    CompletableFuture<List<Siege>> findAll();

    CompletableFuture<Void> save(Siege siege);

    CompletableFuture<Boolean> delete(UUID id);
}

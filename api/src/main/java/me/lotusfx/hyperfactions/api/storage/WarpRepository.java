package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.Warp;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for faction warps.
 */
public interface WarpRepository {
    CompletableFuture<Optional<Warp>> find(UUID factionId, String name);

    CompletableFuture<List<Warp>> findByFaction(UUID factionId);

    CompletableFuture<Void> save(Warp warp);

    CompletableFuture<Boolean> delete(UUID factionId, String name);

    CompletableFuture<Void> deleteByFaction(UUID factionId);
}

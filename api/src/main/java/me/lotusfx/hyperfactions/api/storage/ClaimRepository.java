package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.Claim;
import me.lotusfx.hyperfactions.api.model.ChunkKey;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for claims. {@link #claim(Claim)} must return {@code false} when
 * the chunk is already claimed; the database primary key is the final race guard.
 */
public interface ClaimRepository {
    CompletableFuture<Optional<Claim>> find(ChunkKey key);

    CompletableFuture<List<Claim>> findByFaction(UUID factionId);

    CompletableFuture<List<Claim>> findAll();

    CompletableFuture<Boolean> claim(Claim claim);

    CompletableFuture<Boolean> update(Claim claim);

    CompletableFuture<Boolean> unclaim(ChunkKey key);

    CompletableFuture<Integer> unclaimAll(UUID factionId);

    CompletableFuture<Long> countByFaction(UUID factionId);

    CompletableFuture<Long> count();
}

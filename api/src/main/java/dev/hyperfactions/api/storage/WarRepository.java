package dev.hyperfactions.api.storage;

import dev.hyperfactions.api.model.War;
import dev.hyperfactions.api.model.WarState;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for wars.
 */
public interface WarRepository {
    CompletableFuture<Optional<War>> findById(UUID id);

    CompletableFuture<Optional<War>> findActiveBetween(UUID firstFactionId, UUID secondFactionId);

    CompletableFuture<List<War>> findByState(WarState state);

    CompletableFuture<List<War>> findByFaction(UUID factionId);

    CompletableFuture<List<War>> findAll();

    CompletableFuture<Void> save(War war);

    CompletableFuture<Boolean> delete(UUID id);
}

package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.FactionChest;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for virtual faction chests.
 */
public interface ChestRepository {
    CompletableFuture<Optional<FactionChest>> find(UUID factionId);

    CompletableFuture<Void> save(FactionChest chest);

    CompletableFuture<Boolean> delete(UUID factionId);
}

package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.FactionHome;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for named faction homes.
 */
public interface HomeRepository {
    CompletableFuture<List<FactionHome>> findByFaction(UUID factionId);

    CompletableFuture<Void> save(FactionHome home);

    CompletableFuture<Boolean> delete(UUID homeId);

    CompletableFuture<Void> deleteByFaction(UUID factionId);
}

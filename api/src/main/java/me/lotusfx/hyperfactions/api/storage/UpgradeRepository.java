package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.FactionUpgrade;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for faction upgrade levels.
 */
public interface UpgradeRepository {
    CompletableFuture<List<FactionUpgrade>> findByFaction(UUID factionId);

    CompletableFuture<Void> save(FactionUpgrade upgrade);

    CompletableFuture<Boolean> delete(UUID factionId, String upgradeId);

    CompletableFuture<Void> deleteByFaction(UUID factionId);
}

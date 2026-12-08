package me.lotusfx.hyperfactions.api.service;

import me.lotusfx.hyperfactions.api.model.FactionUpgrade;
import me.lotusfx.hyperfactions.api.model.UpgradeDefinition;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Faction upgrade definitions, purchases and effect lookups.
 */
public interface UpgradeService {
    Collection<UpgradeDefinition> getDefinitions();

    Optional<UpgradeDefinition> getDefinition(String upgradeId);

    CompletableFuture<ActionResult<FactionUpgrade>> purchase(PlatformPlayer player, String upgradeId);

    int getLevel(UUID factionId, String upgradeId);

    double getEffect(UUID factionId, String effect);

    CompletableFuture<Void> reload();
}

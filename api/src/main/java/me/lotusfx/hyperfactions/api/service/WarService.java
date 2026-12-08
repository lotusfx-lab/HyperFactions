package me.lotusfx.hyperfactions.api.service;

import me.lotusfx.hyperfactions.api.model.ChunkKey;
import me.lotusfx.hyperfactions.api.model.Siege;
import me.lotusfx.hyperfactions.api.model.War;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Wars, scores and siege capture.
 */
public interface WarService {
    CompletableFuture<ActionResult<War>> declare(PlatformPlayer player, UUID targetFactionId);

    CompletableFuture<ActionResult<Void>> end(UUID warId, UUID winnerFactionId);

    Optional<War> getWar(UUID warId);

    List<War> getActiveWars();

    CompletableFuture<ActionResult<Siege>> startSiege(PlatformPlayer player, ChunkKey key);

    CompletableFuture<ActionResult<Void>> endSiege(UUID siegeId);

    Optional<Siege> getSiegeAt(ChunkKey key);

    void addScore(UUID warId, UUID factionId, int amount);
}

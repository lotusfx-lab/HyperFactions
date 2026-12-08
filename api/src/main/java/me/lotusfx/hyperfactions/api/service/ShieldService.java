package me.lotusfx.hyperfactions.api.service;

import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * New-faction and purchased shields. A shield prevents overclaiming and siege capture
 * until it expires or is broken by war.
 */
public interface ShieldService {
    boolean hasShield(UUID factionId);

    CompletableFuture<ActionResult<Void>> activate(PlatformPlayer player, UUID factionId, long seconds);

    CompletableFuture<Void> breakShield(UUID factionId, String reason);
}

package dev.hyperfactions.api.service;

import dev.hyperfactions.api.model.Claim;
import dev.hyperfactions.api.model.ClaimAction;
import dev.hyperfactions.api.model.ClaimFlag;
import dev.hyperfactions.api.model.ChunkKey;
import dev.hyperfactions.api.model.Faction;
import dev.hyperfactions.api.model.FlagState;
import dev.hyperfactions.api.model.Location;
import dev.hyperfactions.api.platform.PlatformPlayer;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Claim ownership, flag evaluation and territory protection.
 */
public interface ClaimService {
    Optional<Claim> getClaim(ChunkKey key);

    Optional<Faction> getFactionAt(ChunkKey key);

    boolean isWilderness(ChunkKey key);

    Collection<Claim> getClaims(UUID factionId);

    int getClaimCount(UUID factionId);

    /**
     * Synchronous protection check used by platform event listeners. Always cheap: it
     * reads only the in-memory claim index and faction cache.
     */
    boolean can(PlatformPlayer player, ChunkKey key, ClaimAction action);

    boolean can(PlatformPlayer player, Location location, ClaimAction action);

    CompletableFuture<ActionResult<Claim>> claim(PlatformPlayer player, ChunkKey key);

    CompletableFuture<ActionResult<Void>> unclaim(PlatformPlayer player, ChunkKey key);

    CompletableFuture<ActionResult<Integer>> unclaimAll(PlatformPlayer player);

    CompletableFuture<ActionResult<Void>> setFlag(PlatformPlayer player, ChunkKey key,
                                                   ClaimFlag flag, FlagState state);

    void sendMap(PlatformPlayer player);

    CompletableFuture<Void> reloadClaims();
}

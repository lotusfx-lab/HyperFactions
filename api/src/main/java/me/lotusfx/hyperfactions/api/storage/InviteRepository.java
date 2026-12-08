package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.Invite;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for faction invitations.
 */
public interface InviteRepository {
    CompletableFuture<Optional<Invite>> find(UUID factionId, UUID playerId);

    CompletableFuture<List<Invite>> findByPlayer(UUID playerId);

    CompletableFuture<List<Invite>> findByFaction(UUID factionId);

    CompletableFuture<Void> save(Invite invite);

    CompletableFuture<Boolean> delete(UUID factionId, UUID playerId);

    CompletableFuture<Void> deleteByFaction(UUID factionId);

    CompletableFuture<Integer> deleteExpired(Instant now);
}

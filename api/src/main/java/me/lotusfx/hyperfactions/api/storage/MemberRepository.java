package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.FactionMember;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for faction memberships.
 */
public interface MemberRepository {
    CompletableFuture<Optional<FactionMember>> findByPlayer(UUID playerId);

    CompletableFuture<Optional<FactionMember>> find(UUID factionId, UUID playerId);

    CompletableFuture<List<FactionMember>> findByFaction(UUID factionId);

    CompletableFuture<List<FactionMember>> findAll();

    CompletableFuture<Void> save(FactionMember member);

    CompletableFuture<Boolean> delete(UUID factionId, UUID playerId);

    CompletableFuture<Void> deleteByFaction(UUID factionId);

    CompletableFuture<Long> countByFaction(UUID factionId);
}

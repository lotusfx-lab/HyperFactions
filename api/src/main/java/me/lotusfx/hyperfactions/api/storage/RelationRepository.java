package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.FactionRelation;
import me.lotusfx.hyperfactions.api.model.RelationEntry;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for symmetric relations. Implementations store one row per pair,
 * normalized by faction id, and translate lookups in either direction.
 */
public interface RelationRepository {
    CompletableFuture<Optional<FactionRelation>> find(UUID factionId, UUID otherFactionId);

    CompletableFuture<List<RelationEntry>> findAllFor(UUID factionId);

    CompletableFuture<List<RelationEntry>> findAll();

    CompletableFuture<Void> set(UUID factionId, UUID otherFactionId, FactionRelation relation);

    CompletableFuture<Void> remove(UUID factionId, UUID otherFactionId);

    CompletableFuture<Void> deleteByFaction(UUID factionId);
}

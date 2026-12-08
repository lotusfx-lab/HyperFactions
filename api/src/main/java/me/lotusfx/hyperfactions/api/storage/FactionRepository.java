package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.Faction;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for factions. {@link #save(Faction)} performs optimistic locking
 * using {@link Faction#getVersion()} and returns the stored faction with the new version.
 */
public interface FactionRepository {
    CompletableFuture<Optional<Faction>> findById(UUID id);

    CompletableFuture<Optional<Faction>> findByName(String name);

    CompletableFuture<List<Faction>> findAll();

    CompletableFuture<Faction> save(Faction faction);

    CompletableFuture<Boolean> delete(UUID id);

    CompletableFuture<Boolean> existsByName(String name);

    CompletableFuture<List<Faction>> searchByName(String query, int limit);

    CompletableFuture<Long> count();
}

package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.QuestProgress;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for quest progress. The owner may be a player or a faction,
 * depending on {@link me.lotusfx.hyperfactions.api.model.QuestScope}.
 */
public interface QuestProgressRepository {
    CompletableFuture<Optional<QuestProgress>> find(UUID ownerId, String questId);

    CompletableFuture<List<QuestProgress>> findByOwner(UUID ownerId);

    CompletableFuture<Void> save(QuestProgress progress);

    CompletableFuture<Boolean> delete(UUID ownerId, String questId);

    CompletableFuture<Void> deleteByOwner(UUID ownerId);

    CompletableFuture<Long> countClaimed(UUID ownerId);
}

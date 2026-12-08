package me.lotusfx.hyperfactions.api.service;

import me.lotusfx.hyperfactions.api.model.ObjectiveType;
import me.lotusfx.hyperfactions.api.model.QuestDefinition;
import me.lotusfx.hyperfactions.api.model.QuestProgress;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Quest definitions, progress tracking and reward claiming.
 */
public interface QuestService {
    Collection<QuestDefinition> getDefinitions();

    Optional<QuestDefinition> getDefinition(String questId);

    CompletableFuture<ActionResult<QuestProgress>> start(PlatformPlayer player, String questId);

    CompletableFuture<QuestProgress> getProgress(UUID ownerId, String questId);

    CompletableFuture<List<QuestProgress>> getProgress(UUID ownerId);

    CompletableFuture<ActionResult<Void>> claimRewards(PlatformPlayer player, String questId);

    void track(PlatformPlayer player, ObjectiveType type, String target, long amount);

    void trackFaction(UUID factionId, ObjectiveType type, String target, long amount);

    CompletableFuture<Void> reload();
}

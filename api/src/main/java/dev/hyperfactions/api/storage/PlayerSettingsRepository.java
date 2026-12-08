package dev.hyperfactions.api.storage;

import dev.hyperfactions.api.model.PlayerSettings;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for per-player preferences.
 */
public interface PlayerSettingsRepository {
    CompletableFuture<Optional<PlayerSettings>> find(UUID playerId);

    CompletableFuture<Void> save(PlayerSettings settings);

    CompletableFuture<Boolean> delete(UUID playerId);
}

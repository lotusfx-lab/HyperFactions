package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.PlayerSettings;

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

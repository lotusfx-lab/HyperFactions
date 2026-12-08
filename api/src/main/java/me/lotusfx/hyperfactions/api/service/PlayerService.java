package me.lotusfx.hyperfactions.api.service;

import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.PlayerSettings;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Player settings and presence hooks.
 */
public interface PlayerService {
    CompletableFuture<PlayerSettings> getSettings(UUID playerId);

    CompletableFuture<Void> saveSettings(PlayerSettings settings);

    CompletableFuture<Void> setLanguage(UUID playerId, String language);

    Optional<Faction> getFaction(UUID playerId);

    void onJoin(PlatformPlayer player);

    void onQuit(PlatformPlayer player);
}

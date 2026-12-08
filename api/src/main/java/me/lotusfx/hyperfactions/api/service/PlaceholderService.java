package me.lotusfx.hyperfactions.api.service;

import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;

import java.util.UUID;

/**
 * Built-in placeholder expansion. On Bukkit this is also exposed through PlaceholderAPI.
 */
public interface PlaceholderService {
    String resolve(PlatformPlayer player, String text);

    String resolve(UUID playerId, String text);
}

package me.lotusfx.hyperfactions.api.platform;

import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.Money;
import me.lotusfx.hyperfactions.api.model.PlayerSettings;
import me.lotusfx.hyperfactions.api.service.ActionResult;
import me.lotusfx.hyperfactions.api.service.OperationResult;

import java.util.Optional;
import java.util.UUID;

/**
 * Source of command execution context in Fabric.
 */
public interface CommandSource {
    Optional<PlatformPlayer> getPlayer();
    UUID getPlayerId();
    boolean isPlayer();
    Optional<PlayerSettings> getSettings();
    void sendMessage(String message);
    boolean hasPermission(String permission);
    EconomyProvider getEconomyProvider();

    default Optional<UUID> getPlayerIdOptional() {
        return getPlayer().map(PlatformPlayer::getId);
    }

    default boolean isPlayerPresent() {
        return getPlayer().isPresent();
    }
}

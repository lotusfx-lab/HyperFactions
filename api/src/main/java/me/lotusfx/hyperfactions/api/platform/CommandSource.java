package me.lotusfx.hyperfactions.api.platform;

import java.util.Optional;

/**
 * Anything that can run a command and receive messages: a player or the server console.
 */
public interface CommandSource {
    String getName();

    boolean hasPermission(String permission);

    boolean isOp();

    boolean isPlayer();

    Optional<PlatformPlayer> getPlayer();

    void sendMessage(String legacyText);

    /** True when the source is a player and currently online. */
    default boolean isOnlinePlayer() {
        final Optional<PlatformPlayer> player = getPlayer();
        return player.isPresent() && player.get().isOnline();
    }
}

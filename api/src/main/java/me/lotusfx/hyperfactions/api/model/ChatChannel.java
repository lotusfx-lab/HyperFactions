package me.lotusfx.hyperfactions.api.model;

/**
 * Chat channel a player is currently using.
 */
public enum ChatChannel {
    GLOBAL,
    LOCAL,
    FACTION,
    ALLY,
    TRUCE;

    public static ChatChannel parse(final String value, final ChatChannel fallback) {
        if (value == null) {
            return fallback;
        }
        for (final ChatChannel channel : values()) {
            if (channel.name().equalsIgnoreCase(value.trim())) {
                return channel;
            }
        }
        return fallback;
    }
}

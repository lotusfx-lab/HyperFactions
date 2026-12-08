package me.lotusfx.hyperfactions.api.model;

/**
 * Tri-state used by claim flags: inherit the faction/config default, explicitly allow,
 * or explicitly deny.
 */
public enum FlagState {
    DEFAULT,
    ALLOW,
    DENY;

    public boolean resolvesTo(final boolean fallback) {
        if (this == ALLOW) {
            return true;
        }
        if (this == DENY) {
            return false;
        }
        return fallback;
    }

    public static FlagState parse(final String value, final FlagState fallback) {
        if (value == null) {
            return fallback;
        }
        for (final FlagState state : values()) {
            if (state.name().equalsIgnoreCase(value.trim())) {
                return state;
            }
        }
        return fallback;
    }
}

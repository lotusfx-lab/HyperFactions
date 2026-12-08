package me.lotusfx.hyperfactions.api;

import java.util.Objects;

/**
 * Process-wide access point for the running API. The core installs the instance during
 * startup and removes it during shutdown. Third-party plugins should call
 * {@link #get()} and handle {@link IllegalStateException} while the plugin is disabled.
 */
public final class HyperFactionsProvider {
    private static volatile HyperFactions instance;

    private HyperFactionsProvider() {
    }

    public static HyperFactions get() {
        final HyperFactions current = instance;
        if (current == null) {
            throw new IllegalStateException("Hyper Factions is not running");
        }
        return current;
    }

    public static HyperFactions getOrNull() {
        return instance;
    }

    public static void install(final HyperFactions api) {
        instance = Objects.requireNonNull(api, "api");
    }

    public static void uninstall(final HyperFactions api) {
        if (instance == api) {
            instance = null;
        }
    }
}

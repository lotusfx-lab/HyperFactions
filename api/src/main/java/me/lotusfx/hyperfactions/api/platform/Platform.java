package me.lotusfx.hyperfactions.api.platform;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * The adapter between the platform-independent core and one server implementation.
 * The platform object is created before the core starts and owns all native handles.
 */
public interface Platform {
    PlatformType getType();

    /** Human-readable server/version string, e.g. {@code Paper 1.21.4}. */
    String getServerVersion();

    /** Minor Minecraft version used for message/item compatibility (8, 16, 21, ...). */
    int getMinecraftMinor();

    java.nio.file.Path getDataDirectory();

    Logger getLogger();

    Scheduler getScheduler();

    Optional<PlatformPlayer> getPlayer(UUID id);

    Optional<PlatformPlayer> getPlayer(String name);

    Collection<PlatformPlayer> getOnlinePlayers();

    void broadcast(String legacyText);

    /**
     * Registers a root command. The core dispatcher owns argument parsing; the adapter
     * only connects the native command to the executor.
     */
    void registerCommand(String name, CommandExecutor executor, String... aliases);

    boolean isPrimaryThread();

    void runSync(Runnable task);

    /** Runs a command from the console, used by command rewards and console menu actions. */
    boolean dispatchConsoleCommand(String command);

    /** Vault (or equivalent) bridge, or {@code null} when player money is internal. */
    default EconomyProvider getEconomyProvider() {
        return null;
    }
}

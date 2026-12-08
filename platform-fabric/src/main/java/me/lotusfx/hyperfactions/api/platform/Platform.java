package me.lotusfx.hyperfactions.api.platform;
import java.util.UUID;

/**
 * Fabric-specific platform implementation.
 * The core logic is completely platform-neutral (in @{@link CoreServiceImpl}).
 */
class FabricPlatform {
    // Platform methods are invoked through the CommandService and service layer
    // which uses the platform-neutral CommandSource SPI.

    public static void registerCommand(String name, Runnable command) {
        // Fabric command registration placeholder
    }

    public static void dispatchConsoleCommand(String command) {
        // Fabric console command handling
    }

    public static boolean hasPermission(Object player, String permission) {
        return false;
    }

    public static Object getPlayer(UUID uuid) {
        return null;
    }

    public static java.util.Collection<Object> getOnlinePlayers() {
        return java.util.Collections.emptyList();
    }

    public static EconomyProvider getEconomyProvider() {
        return null;
    }

    public static void reload() {
        // Reload configuration
    }

    public static void shutdown() {
        // Cleanup on plugin unload
    }
}

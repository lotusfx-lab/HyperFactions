package me.lotusfx.hyperfactions.platform.bukkit;

import me.lotusfx.hyperfactions.api.model.Location;
import me.lotusfx.hyperfactions.api.platform.*;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Bukkit platform adapter implementing the Platform SPI.
 */
public class BukkitPlatform implements Platform {

    private final org.bukkit.plugin.java.JavaPlugin plugin;
    private final BukkitScheduler scheduler;

    public BukkitPlatform(org.bukkit.plugin.java.JavaPlugin plugin) {
        this.plugin = plugin;
        this.scheduler = new BukkitScheduler(plugin);
    }

    @Override
    public PlatformType getType() {
        return PlatformType.BUKKIT;
    }

    @Override
    public String getServerVersion() {
        return plugin.getServer().getName() + " " + plugin.getServer().getVersion();
    }

    @Override
    public int getMinecraftMinor() {
        // Parse minor version from Bukkit version string
        String version = plugin.getServer().getBukkitVersion();
        // Format is usually like "1.21.4-..." or "26.3-..."
        try {
            String[] parts = version.split("-")[0].split("\\.");
            if (parts.length >= 2) {
                return Integer.parseInt(parts[1]);
            }
        } catch (NumberFormatException ignored) {
        }
        return 8; // Safe default
    }

    @Override
    public Path getDataDirectory() {
        return plugin.getDataFolder().toPath();
    }

    @Override
    public Logger getLogger() {
        return plugin.getLogger();
    }

    @Override
    public Scheduler getScheduler() {
        return scheduler;
    }

    @Override
    public Optional<PlatformPlayer> getPlayer(UUID id) {
        Player p = Bukkit.getPlayer(id);
        if (p == null || !p.isOnline()) return Optional.empty();
        return Optional.of(new BukkitPlatformPlayer(p));
    }

    @Override
    public Optional<PlatformPlayer> getPlayer(String name) {
        Player p = Bukkit.getPlayerExact(name);
        if (p == null || !p.isOnline()) return Optional.empty();
        return Optional.of(new BukkitPlatformPlayer(p));
    }

    @Override
    public Collection<PlatformPlayer> getOnlinePlayers() {
        return Bukkit.getOnlinePlayers().stream()
                .map(BukkitPlatformPlayer::new)
                .collect(Collectors.toList());
    }

    @Override
    public void broadcast(String legacyText) {
        Bukkit.broadcastMessage(legacyText);
    }

    @Override
    public void registerCommand(String name, CommandExecutor executor, String... aliases) {
        // Build a handler closure shared by existing + freshly-registered commands
        final CommandExecutor exec = executor;
        org.bukkit.command.CommandExecutor bukkitExecutor = new org.bukkit.command.CommandExecutor() {
            @Override
            public boolean onCommand(CommandSender sender, org.bukkit.command.Command cmd, String label, String[] args) {
                CommandSource source = sender instanceof Player
                        ? new BukkitPlatformPlayer((Player) sender)
                        : new BukkitConsoleSource(sender);
                return exec.execute(source, label, args);
            }
        };

        // 1. Prefer plugin.yml-declared commands (Bukkit auto-registers them at startup)
        if (plugin instanceof org.bukkit.plugin.java.JavaPlugin) {
            org.bukkit.command.PluginCommand existing =
                    ((org.bukkit.plugin.java.JavaPlugin) plugin).getCommand(name);
            if (existing != null) {
                existing.setExecutor(bukkitExecutor);
                // merge aliases
                if (aliases != null && aliases.length > 0) {
                    java.util.List<String> merged = new java.util.ArrayList<String>();
                    if (existing.getAliases() != null) merged.addAll(existing.getAliases());
                    for (String a : aliases) {
                        if (a != null && !a.isEmpty() && !merged.contains(a)) merged.add(a);
                    }
                    existing.setAliases(merged);
                }
                return;
            }
        }

        // 2. Register a fresh command into Bukkit's command map (reflection for Spigot 1.8.8)
        try {
            java.lang.reflect.Field commandMapField = Bukkit.getPluginManager().getClass().getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            org.bukkit.command.CommandMap commandMap = (org.bukkit.command.CommandMap) commandMapField.get(Bukkit.getPluginManager());

            org.bukkit.command.Command command = new org.bukkit.command.Command(name, "HyperFactions command", "/" + name,
                    java.util.Arrays.asList(aliases == null ? new String[0] : aliases)) {
                @Override
                public boolean execute(CommandSender sender, String label, String[] args) {
                    CommandSource source = sender instanceof Player
                            ? new BukkitPlatformPlayer((Player) sender)
                            : new BukkitConsoleSource(sender);
                    return exec.execute(source, label, args);
                }
            };

            commandMap.register(plugin.getName(), command);
        } catch (Exception e) {
            plugin.getLogger().warning("Could not register command '" + name + "': " + e.getMessage());
        }
    }

    @Override
    public boolean isPrimaryThread() {
        return Bukkit.isPrimaryThread();
    }

    @Override
    public void runSync(Runnable task) {
        scheduler.runSync(task);
    }

    @Override
    public boolean dispatchConsoleCommand(String command) {
        return Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
    }

    @Override
    public EconomyProvider getEconomyProvider() {
        return null; // Vault economy can be added later
    }

    /**
     * Simple console command source.
     */
    private static class BukkitConsoleSource implements CommandSource {
        private final CommandSender sender;

        BukkitConsoleSource(CommandSender sender) {
            this.sender = sender;
        }

        @Override
        public String getName() {
            return sender.getName();
        }

        @Override
        public void sendMessage(String legacyText) {
            sender.sendMessage(legacyText);
        }

        @Override
        public boolean hasPermission(String permission) {
            return sender.hasPermission(permission);
        }

        @Override
        public boolean isOp() {
            return sender.isOp();
        }

        @Override
        public boolean isPlayer() {
            return false;
        }

        @Override
        public Optional<PlatformPlayer> getPlayer() {
            return Optional.empty();
        }
    }
}
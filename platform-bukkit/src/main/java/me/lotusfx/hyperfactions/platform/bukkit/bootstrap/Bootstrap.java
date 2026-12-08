package me.lotusfx.hyperfactions.platform.bukkit.bootstrap;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

/**
 * Tiny bootstrap JAR entry point.
 * 
 * <p>Keeps the shipped JAR small. At server start it downloads all required runtime
 * libraries (Adventure, economy, storage, etc.), injects them into the classpath,
 * optionally downloads optional Bukkit plugins, then loads the real HyperFactions plugin.
 */
public class Bootstrap extends JavaPlugin {

    @Override
    public void onEnable() {
        try {
            saveDefaultConfig();
        } catch (Exception ignored) {
        }

        boolean downloadDependencies = getConfig().getBoolean("bootstrap.download-dependencies", true);
        boolean downloadOptionalPlugins = getConfig().getBoolean("bootstrap.download-optional-plugins", true);

        if (downloadDependencies) {
            File libDir = new File(getDataFolder(), "libs");
            DependencyManager.bootstrapMaven(libDir, getClassLoader(), getLogger());
        }

        if (downloadOptionalPlugins) {
            File pluginsFolder = getDataFolder().getParentFile();
            DependencyManager.bootstrapOptionalPlugins(pluginsFolder, getLogger(), true);
        }

        // Load real plugin
        try {
            Class<?> real = Class.forName(
                    "me.lotusfx.hyperfactions.platform.bukkit.HyperFactionsBukkitPlugin",
                    true,
                    getClassLoader());
            real.getMethod("enable", JavaPlugin.class).invoke(null, this);

            // Register simple admin command for reload + update checks
            registerBootstrapCommands();
        } catch (Exception e) {
            getLogger().severe("Failed to start HyperFactions after bootstrapping: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void registerBootstrapCommands() {
        org.bukkit.command.PluginCommand command = getCommand("hyperfactions");
        if (command == null) return;
        final Bootstrap self = this;
        command.setExecutor(new org.bukkit.command.CommandExecutor() {
            @Override
            public boolean onCommand(org.bukkit.command.CommandSender sender,
                                     org.bukkit.command.Command cmd,
                                     String label, String[] args) {
                if (args.length >= 1 && args[0].equalsIgnoreCase("reload")) {
                    if (!sender.hasPermission("hyperfactions.reload") && !sender.isOp()) {
                        sender.sendMessage("§cNo permission.");
                        return true;
                    }
                    try {
                        Class<?> real = Class.forName(
                                "me.lotusfx.hyperfactions.platform.bukkit.HyperFactionsBukkitPlugin",
                                true, getClassLoader());
                        real.getMethod("reload", JavaPlugin.class).invoke(null, self);
                        sender.sendMessage("§aHyperFactions reloaded. Config update checks run.");
                    } catch (Exception e) {
                        sender.sendMessage("§cReload failed: " + e.getMessage());
                    }
                    return true;
                }
                if (args.length >= 1 && args[0].equalsIgnoreCase("version")) {
                    sender.sendMessage("§6HyperFactions v" + getDescription().getVersion());
                    return true;
                }
                sender.sendMessage("§6HyperFactions v" + getDescription().getVersion() + " §7- try /hyperfactions reload");
                return true;
            }
        });
    }

    @Override
    public void onDisable() {
        try {
            Class<?> real = Class.forName(
                    "me.lotusfx.hyperfactions.platform.bukkit.HyperFactionsBukkitPlugin",
                    true,
                    getClassLoader());
            real.getMethod("disable", JavaPlugin.class).invoke(null, this);
        } catch (Exception e) {
            getLogger().warning("Error during HyperFactions shutdown: " + e.getMessage());
        }
    }
}

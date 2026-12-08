package me.lotusfx.hyperfactions.platform.bukkit;

import me.lotusfx.hyperfactions.api.HyperFactions;
import me.lotusfx.hyperfactions.api.platform.Platform;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * HyperFactions Bukkit plugin.
 * Universal plugin that works on Bukkit, Spigot, Paper, Purpur, Folia, Glowstone.
 */
public class HyperFactionsBukkitPlugin extends JavaPlugin {

    private static HyperFactionsBukkitPlugin instance;
    private Platform platform;

    @Override
    public void onEnable() {
        instance = this;
        
        getLogger().info("HyperFactions v1.0.0 starting on " + getServer().getName() + " " + getServer().getVersion());
        
        // Initialize platform
        platform = new BukkitPlatform(this);
        
        getLogger().info("HyperFactions enabled successfully!");
    }

    @Override
    public void onDisable() {
        getLogger().info("HyperFactions shutting down...");
    }

    public static HyperFactionsBukkitPlugin getInstance() {
        return instance;
    }

    public Platform getPlatform() {
        return platform;
    }
}
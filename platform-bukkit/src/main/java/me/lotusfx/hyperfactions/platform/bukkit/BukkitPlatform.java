package me.lotusfx.hyperfactions.platform.bukkit;

import me.lotusfx.hyperfactions.api.platform.*;
import me.lotusfx.hyperfactions.api.model.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.plugin.*;

import java.util.*;
import java.util.UUID;

/**
 * Bukkit/Spigot/Paper platform implementation.
 * This is the default platform adapter for the HyperFactions plugin.
 * 
 * @author lotusfx-lab
 * @version 1.0.0
 */
public class BukkitPlatform implements Platform {

    private final HyperFactionsPlugin plugin;
    
    public BukkitPlatform(HyperFactionsPlugin plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public void registerCommand(String name, CommandExecutor executor, String[] aliases) {
        // Register command with Bukkit's command map
        // Implementation depends on the command framework used
    }
    
    @Override
    public boolean execute(CommandSource source, String label, String[] args) {
        // Handle command execution
        return false;
    }
    
    @Override
    public boolean isPlayerOnline(UUID player) {
        Player p = Bukkit.getPlayer(player);
        return p != null && p.isOnline();
    }
    
    @Override
    public PlatformPlayer getPlayer(UUID uuid) {
        Player p = Bukkit.getPlayer(uuid);
        if (p == null) return null;
        return new BukkitPlatformPlayer(p);
    }
    
    @Override
    public java.util.Collection<PlatformPlayer> getOnlinePlayers() {
        List<PlatformPlayer> players = new java.util.ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            players.add(new BukkitPlatformPlayer(p));
        }
        return players;
    }
    
    @Override
    public EconomyProvider getEconomyProvider() {
        // Return Vault economy provider if available
        return plugin.getEconomyProvider();
    }
    
    @Override
    public void reload() {
        // Reload configuration
        plugin.reloadConfig();
    }
    
    @Override
    public void shutdown() {
        // Cleanup on unload
    }
    
    /**
     * Bukkit-specific PlatformPlayer implementation.
     */
    public static class BukkitPlatformPlayer implements PlatformPlayer {
        private final Player player;
        
        public BukkitPlatformPlayer(Player player) {
            this.player = player;
        }
        
        @Override
        public UUID getId() {
            return player.getUniqueId();
        }
        
        @Override
        public String getName() {
            return player.getName();
        }
        
        @Override
        public boolean hasPermission(String permission) {
            return player.hasPermission(permission);
        }
        
        @Override
        public void sendMessage(String message) {
            player.sendMessage(message);
        }
    }
}

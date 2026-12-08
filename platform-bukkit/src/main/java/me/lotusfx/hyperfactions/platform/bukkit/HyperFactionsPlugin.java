package me.lotusfx.hyperfactions.platform.bukkit;

import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.service.*;
import me.lotusfx.hyperfactions.api.command.*;
import org.bukkit.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.player.*;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.command.CommandMap;

import java.lang.reflect.Field;
import java.util.*;
import java.util.logging.Level;
import java.util.UUID;

/**
 * Main HyperFactions plugin class for Bukkit/Spigot/Paper.
 * This class extends JavaPlugin and serves as the entry point
 * for the Bukkit platform adapter.
 * 
 * @author lotusfx-lab
 * @version 1.0.0
 */
public class HyperFactionsPlugin extends JavaPlugin implements HyperFactionsApi {

    private EconomyService economyService;
    private FactionService factionService;
    private ClaimService claimService;
    private PowerService powerService;
    private QuestService questService;
    private WarService warService;
    private ShieldService shieldService;
    private UpgradeService upgradeService;
    private LeaderboardService leaderboardService;
    private PermissionService permissionService;
    private ChatService chatService;
    private PlayerService playerService;
    private AuditService auditService;
    private Platform platform;
    private ConfigManager configManager;
    private UpdateChecker updateChecker;
    private long lastUpdateCheck = 0;
    private CommandHandler commandHandler;
    private BukkitCommandHandler bukkitCommandHandler;

    @Override
    public void onEnable() {
        // Initialize configuration
        configManager = new ConfigManager(this);
        getConfig().options().copyDefaults(true);
        saveDefaultConfig();
        
        // Initialize update checker
        updateChecker = new UpdateChecker(this);
        lastUpdateCheck = System.currentTimeMillis();
        
        // Log plugin startup
        getLogger().info("§aHyperFactions §7v" + getDescription().getVersion() + " §erenabled!");
        
        // Register platform
        platform = new BukkitPlatform(this);
        
        // Initialize services
        initializeServices();
        
        // Register events
        registerEvents();
        
        // Register commands
        registerCommands();
        
        // Schedule initial update check
        scheduleUpdateCheck();
    }
    
    @Override
    public void onDisable() {
        // Cleanup services
        if (platform != null) {
            platform.shutdown();
        }
        
        // Save data
        if (factionService != null) {
            factionService.saveData();
        }
        if (claimService != null) {
            claimService.saveData();
        }
        
        // Unregister commands
        if (bukkitCommandHandler != null) {
            try {
                bukkitCommandHandler.unregisterCommands();
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Failed to unregister commands", e);
            }
        }
        
        getLogger().info("§aHyperFactions §7v" + getDescription().getVersion() + " §aderived!");
    }
    
    private void initializeServices() {
        // Initialize all core services
        economyService = new EconomyService(this);
        factionService = new FactionService(this);
        claimService = new ClaimService(this);
        powerService = new PowerService(this);
        questService = new QuestService(this);
        warService = new WarService(this);
        shieldService = new ShieldService(this);
        upgradeService = new UpgradeService(this);
        leaderboardService = new LeaderboardService(this);
        permissionService = new PermissionService(this);
        chatService = new ChatService(this);
        playerService = new PlayerService(this);
        auditService = new AuditService(this);
    }
    
    private void registerCommands() {
        bukkitCommandHandler = new BukkitCommandHandler(this, new CommandHandler(this, platform));
        try {
            CommandMap commandMap = getCommandMap();
            if (commandMap != null) {
                bukkitCommandHandler.registerCommands(commandMap);
            } else {
                // Try to get it via reflection
                Field f = getClass().getDeclaredField("commandMap");
                f.setAccessible(true);
                commandMap = (CommandMap) f.get(this);
                bukkitCommandHandler.registerCommands(commandMap);
            }
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to register commands", e);
        }
        
        getLogger().info("Registered " + bukkitCommandHandler.registeredCommands.size() + " commands.");
    }
    
    private void unregisterCommands() throws Exception {
        if (bukkitCommandHandler != null) {
            bukkitCommandHandler.unregisterCommands();
        }
    }
    
    private void registerEvents() {
        // Register Bukkit events
        getServer().getPluginManager().registerEvents(new PlayerJoinListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerQuitListener(this), this);
        getServer().getPluginManager().registerEvents(new FactionClaimListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
    }
    
    private void scheduleUpdateCheck() {
        // Schedule the next update check
        getServer().getScheduler().runTaskLater(this, () -> {
            checkForUpdates();
            // Schedule next check
            scheduleUpdateCheck();
        }, 20L * (updateChecker.getCheckInterval()));
    }
    
    private void checkForUpdates() {
        if (!updateChecker.isEnabled()) {
            return;
        }
        
        long now = System.currentTimeMillis();
        if (now - lastUpdateCheck < updateChecker.getCheckInterval() * 1000) {
            return;
        }
        
        lastUpdateCheck = now;
        updateChecker.checkForUpdate();
    }
    
    // =========================================================================
    // HyperFactionsApi Interface Implementations
    // =========================================================================
    
    @Override
    public FactionService getFactions() {
        return factionService;
    }
    
    @Override
    public ClaimService getClaims() {
        return claimService;
    }
    
    @Override
    public PowerService getPower() {
        return powerService;
    }
    
    @Override
    public EconomyService getEconomy() {
        return economyService;
    }
    
    @Override
    public QuestService getQuests() {
        return questService;
    }
    
    @Override
    public WarService getWars() {
        return warService;
    }
    
    @Override
    public ShieldService getShields() {
        return shieldService;
    }
    
    @Override
    public UpgradeService getUpgrades() {
        return upgradeService;
    }
    
    @Override
    public LeaderboardService getLeaderboards() {
        return leaderboardService;
    }
    
    @Override
    public PermissionService getPermissions() {
        return permissionService;
    }
    
    @Override
    public ChatService getChat() {
        return chatService;
    }
    
    @Override
    public PlayerService getPlayers() {
        return playerService;
    }
    
    @Override
    public AuditService getAudit() {
        return auditService;
    }
    
    @Override
    public Platform getPlatform() {
        return platform;
    }
    
    @Override
    public ConfigManager getConfigManager() {
        return configManager;
    }
    
    // =========================================================================
    // Additional utility methods
    // =========================================================================
    
    /**
     * Get a player by UUID.
     *
     * @param uuid Player UUID
     * @return Player object, or null if not found
     */
    public Player getPlayer(UUID uuid) {
        return getServer().getPlayer(uuid);
    }
    
    /**
     * Broadcast a message to all online players.
     *
     * @param message Message to broadcast (can contain color codes)
     */
    public void broadcastMessage(String message) {
        getServer().broadcastMessage(message);
    }
    
    /**
     * Get the scoreboard manager.
     *
     * @return ScoreboardManager, or null if not available
     */
    public ScoreboardManager getScoreboardManager() {
        return getServer().getScoreboardManager();
    }
}

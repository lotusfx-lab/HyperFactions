package me.lotusfx.hyperfactions.platform.bukkit;

import me.lotusfx.hyperfactions.api.HyperFactions;
import me.lotusfx.hyperfactions.api.event.EventBus;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.service.*;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.core.command.CommandServices;

/**
 * Simple {@link HyperFactions} facade backed by a fully wired {@link CommandServices} bundle.
 */
public final class SimpleHyperFactions implements HyperFactions {

    private final CommandServices services;
    private final EventBus events;
    private final Platform platform;
    private final Storage storage;
    private final AuditService audit;
    private volatile boolean ready = true;

    public SimpleHyperFactions(CommandServices services, EventBus events, Platform platform,
                               Storage storage, AuditService audit) {
        this.services = services;
        this.events = events;
        this.platform = platform;
        this.storage = storage;
        this.audit = audit;
    }

    @Override public FactionService getFactions() { return services.factions; }
    @Override public ClaimService getClaims() { return services.claims; }
    @Override public PowerService getPower() { return services.power; }
    @Override public EconomyService getEconomy() { return services.economy; }
    @Override public QuestService getQuests() { return services.quests; }
    @Override public UpgradeService getUpgrades() { return services.upgrades; }
    @Override public WarService getWars() { return services.wars; }
    @Override public ShieldService getShields() { return services.shields; }
    @Override public ChatService getChat() { return services.chat; }
    @Override public PlayerService getPlayers() { return services.players; }
    @Override public PermissionService getPermissions() { return services.permissions; }
    @Override public PlaceholderService getPlaceholders() { return services.placeholders; }
    @Override public GuiService getGui() { return services.gui; }
    @Override public LeaderboardService getLeaderboards() { return services.leaderboards; }
    @Override public AuditService getAudit() { return audit; }
    @Override public EventBus getEvents() { return events; }
    @Override public Platform getPlatform() { return platform; }
    @Override public Storage getStorage() { return storage; }
    @Override public boolean isReady() { return ready; }

    @Override
    public void reload() {
        HyperFactionsBukkitPlugin.reload(HyperFactionsBukkitPlugin.getInstance());
    }

    public CommandServices getServices() { return services; }
    public void shutdown() { ready = false; }
}

package dev.hyperfactions.api;

import dev.hyperfactions.api.event.EventBus;
import dev.hyperfactions.api.platform.Platform;
import dev.hyperfactions.api.service.AuditService;
import dev.hyperfactions.api.service.ChatService;
import dev.hyperfactions.api.service.ClaimService;
import dev.hyperfactions.api.service.EconomyService;
import dev.hyperfactions.api.service.FactionService;
import dev.hyperfactions.api.service.GuiService;
import dev.hyperfactions.api.service.LeaderboardService;
import dev.hyperfactions.api.service.PermissionService;
import dev.hyperfactions.api.service.PlaceholderService;
import dev.hyperfactions.api.service.PlayerService;
import dev.hyperfactions.api.service.PowerService;
import dev.hyperfactions.api.service.QuestService;
import dev.hyperfactions.api.service.ShieldService;
import dev.hyperfactions.api.service.UpgradeService;
import dev.hyperfactions.api.service.WarService;
import dev.hyperfactions.api.storage.Storage;

/**
 * Public entry point to a running Hyper Factions instance.
 */
public interface HyperFactions {
    FactionService getFactions();

    ClaimService getClaims();

    PowerService getPower();

    EconomyService getEconomy();

    QuestService getQuests();

    UpgradeService getUpgrades();

    WarService getWars();

    ShieldService getShields();

    ChatService getChat();

    PlayerService getPlayers();

    PermissionService getPermissions();

    PlaceholderService getPlaceholders();

    GuiService getGui();

    LeaderboardService getLeaderboards();

    AuditService getAudit();

    EventBus getEvents();

    Platform getPlatform();

    Storage getStorage();

    boolean isReady();

    void reload();
}

package me.lotusfx.hyperfactions.api;

import me.lotusfx.hyperfactions.api.event.EventBus;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.service.AuditService;
import me.lotusfx.hyperfactions.api.service.ChatService;
import me.lotusfx.hyperfactions.api.service.ClaimService;
import me.lotusfx.hyperfactions.api.service.EconomyService;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.api.service.GuiService;
import me.lotusfx.hyperfactions.api.service.LeaderboardService;
import me.lotusfx.hyperfactions.api.service.PermissionService;
import me.lotusfx.hyperfactions.api.service.PlaceholderService;
import me.lotusfx.hyperfactions.api.service.PlayerService;
import me.lotusfx.hyperfactions.api.service.PowerService;
import me.lotusfx.hyperfactions.api.service.QuestService;
import me.lotusfx.hyperfactions.api.service.ShieldService;
import me.lotusfx.hyperfactions.api.service.UpgradeService;
import me.lotusfx.hyperfactions.api.service.WarService;
import me.lotusfx.hyperfactions.api.storage.Storage;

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

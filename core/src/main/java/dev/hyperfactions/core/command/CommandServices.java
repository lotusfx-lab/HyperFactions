package dev.hyperfactions.core.command;

import dev.hyperfactions.api.platform.Platform;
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
import dev.hyperfactions.core.config.Settings;
import dev.hyperfactions.core.service.HomeServiceImpl;
import dev.hyperfactions.core.service.WarpServiceImpl;
import dev.hyperfactions.core.state.FactionCache;
import dev.hyperfactions.core.text.LanguageManager;
import dev.hyperfactions.core.text.MessageService;

import java.util.concurrent.Executor;

/**
 * Constructor-injected service bundle for the command layer. Keeping it in one object
 * avoids a twenty-argument constructor without hiding dependencies.
 */
public final class CommandServices {
    public final Platform platform;
    public final Storage storage;
    public final LanguageManager languages;
    public final MessageService messages;
    public final FactionCache factionCache;
    public final FactionService factions;
    public final ClaimService claims;
    public final PowerService power;
    public final EconomyService economy;
    public final QuestService quests;
    public final UpgradeService upgrades;
    public final WarService wars;
    public final ShieldService shields;
    public final ChatService chat;
    public final PlayerService players;
    public final PermissionService permissions;
    public final PlaceholderService placeholders;
    public final GuiService gui;
    public final LeaderboardService leaderboards;
    public final HomeServiceImpl homes;
    public final WarpServiceImpl warps;
    public final Executor executor;
    public volatile Settings settings;

    public Runnable reloadAction = new Runnable() {
        @Override
        public void run() {
        }
    };
    public Runnable saveAction = new Runnable() {
        @Override
        public void run() {
        }
    };
    public String version = "dev";

    @SuppressWarnings("checkstyle:ParameterNumber")
    public CommandServices(final Platform platform, final Storage storage,
                           final LanguageManager languages, final MessageService messages,
                           final FactionCache factionCache, final FactionService factions,
                           final ClaimService claims, final PowerService power,
                           final EconomyService economy, final QuestService quests,
                           final UpgradeService upgrades, final WarService wars,
                           final ShieldService shields, final ChatService chat,
                           final PlayerService players, final PermissionService permissions,
                           final PlaceholderService placeholders, final GuiService gui,
                           final LeaderboardService leaderboards, final HomeServiceImpl homes,
                           final WarpServiceImpl warps, final Settings settings,
                           final Executor executor) {
        this.platform = platform;
        this.storage = storage;
        this.languages = languages;
        this.messages = messages;
        this.factionCache = factionCache;
        this.factions = factions;
        this.claims = claims;
        this.power = power;
        this.economy = economy;
        this.quests = quests;
        this.upgrades = upgrades;
        this.wars = wars;
        this.shields = shields;
        this.chat = chat;
        this.players = players;
        this.permissions = permissions;
        this.placeholders = placeholders;
        this.gui = gui;
        this.leaderboards = leaderboards;
        this.homes = homes;
        this.warps = warps;
        this.settings = settings;
        this.executor = executor;
    }
}

package me.lotusfx.hyperfactions.platform.bukkit;

import me.lotusfx.hyperfactions.api.HyperFactions;
import me.lotusfx.hyperfactions.api.HyperFactionsProvider;
import me.lotusfx.hyperfactions.api.event.EventBus;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.platform.PlatformType;
import me.lotusfx.hyperfactions.api.service.*;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.core.command.CommandServiceImpl;
import me.lotusfx.hyperfactions.core.command.CommandServices;
import me.lotusfx.hyperfactions.core.config.Settings;
import me.lotusfx.hyperfactions.core.config.YamlConfig;
import me.lotusfx.hyperfactions.core.gui.GuiServiceImpl;
import me.lotusfx.hyperfactions.core.service.*;
import me.lotusfx.hyperfactions.core.state.FactionCache;
import me.lotusfx.hyperfactions.core.state.PlayerSettingsCache;
import me.lotusfx.hyperfactions.core.text.LanguageManager;
import me.lotusfx.hyperfactions.core.text.MessageRenderer;
import me.lotusfx.hyperfactions.core.text.MessageService;
import me.lotusfx.hyperfactions.core.util.ResourceFiles;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Executor;
import java.util.logging.Logger;

/**
 * Constructs every HyperFactions core service + the command dispatcher + a {@link HyperFactions}
 * facade, registers Bukkit/Fabric commands, and installs {@link HyperFactionsProvider}.
 * Turns the complete roadmap into one working platform install.
 */
public final class CorePluginWiring {

    private static CommandServiceImpl commandService;
    private static HyperFactions apiInstance;

    private CorePluginWiring() {
    }

    public static CommandServiceImpl getCommandService() { return commandService; }
    public static HyperFactions getApi() { return apiInstance; }

    /**
     * Build + install everything.
     *
     * @param platform platform adapter
     * @param storage initialized storage
     * @param events event bus
     * @param dataDirectory plugin data folder
     * @param version plugin version
     * @param executor async executor
     * @param logger logger
     * @return constructed command dispatcher
     */
    public static CommandServiceImpl wire(final Platform platform, final Storage storage,
                                          final EventBus events, final Path dataDirectory,
                                          final String version, final Executor executor,
                                          final Logger logger) {
        // ---- Resources ----
        extractResources(dataDirectory, logger);

        // ---- Settings ----
        final Settings settings = loadSettings(dataDirectory, logger);

        // ---- Text ----
        MessageRenderer renderer = new MessageRenderer(platform.getMinecraftMinor());
        LanguageManager languages = new LanguageManager(renderer, logger);
        languages.load(dataDirectory, settings.getMessages().getDefaultLanguage(),
                settings.getMessages().getFallbackLanguage());

        MessageService messages = new MessageService(languages, settings.getMessages(), platform,
                playerId -> null);

        // ---- Cache ----
        FactionCache factionCache = new FactionCache();
        PlayerSettingsCache playerSettingsCache = new PlayerSettingsCache();

        // ---- Services (dependency order) ----
        AuditService audit = new AuditServiceImpl(storage, logger);

        EconomyService economy = new EconomyServiceImpl(storage, platform, events, settings,
                executor, logger);

        FactionService factions = new FactionServiceImpl(platform, storage, factionCache, settings,
                messages, events, audit, economy, executor, logger);

        UpgradeService upgrades = new UpgradeServiceImpl(platform, storage, factions, economy,
                settings, executor, logger);

        PowerService power = new PowerServiceImpl(factions, upgrades, settings, executor);

        ClaimService claims = new ClaimServiceImpl(platform, storage, factions, power, upgrades,
                economy, messages, events, settings, executor, logger);

        ShieldService shields = new ShieldServiceImpl(factions, factionCache, storage, settings,
                executor, logger);

        WarService wars = new WarServiceImpl(platform, storage, factions, claims, shields, economy,
                settings, executor, logger);

        QuestService quests = new QuestServiceImpl(platform, storage, factions, factionCache,
                economy, messages, events, settings, executor, logger);

        ChatService chat = new ChatServiceImpl(platform, factions, messages, settings);

        PlayerService players = new PlayerServiceImpl(storage, factions, playerSettingsCache,
                executor, logger);

        PermissionService permissions = new PermissionServiceImpl(factions, settings);

        PlaceholderService placeholders = new PlaceholderServiceImpl(platform, factions, claims,
                power, settings);

        LeaderboardService leaderboards = new LeaderboardServiceImpl(factions, claims, power,
                economy, executor);

        HomeServiceImpl homes = new HomeServiceImpl(platform, storage, factions, upgrades, messages,
                settings, executor, logger);

        WarpServiceImpl warps = new WarpServiceImpl(platform, storage, factions, upgrades, economy,
                messages, settings, executor, logger);

        GuiService gui = new GuiServiceImpl(platform, placeholders, languages, settings, executor,
                logger);

        // ---- Command service ----
        CommandServices services = new CommandServices(platform, storage, languages, messages,
                factionCache, factions, claims, power, economy, quests, upgrades, wars, shields,
                chat, players, permissions, placeholders, gui, leaderboards, homes, warps, settings,
                executor);

        services.reloadAction = () -> {
            // Reload + re-check config
            HyperFactionsBukkitPlugin.reload(HyperFactionsBukkitPlugin.getInstance());
        };
        services.saveAction = () -> {
            // best-effort save hook
            try {
                if (storage != null) {
                    // storage persists per-operation; nothing extra needed
                }
            } catch (Exception ignored) {
            }
        };
        services.version = version == null ? "1.0.0" : version;

        commandService = new CommandServiceImpl(services, dataDirectory, logger);

        // ---- Register root command + aliases ----
        platform.registerCommand("factions", commandService, "f", "hf", "faction", "fac");

        // ---- API facade ----
        apiInstance = new SimpleHyperFactions(services, events, platform, storage, audit);
        HyperFactionsProvider.install(apiInstance);

        // ---- Hydrate caches ----
        try {
            factionCache.load(storage);
        } catch (Exception e) {
            logger.warning("Could not hydrate faction cache: " + e.getMessage());
        }

        // ---- Periodic tasks ----
        try {
            // Power regeneration
            Settings.Power powerSettings = settings.getPower();
            if (powerSettings.getRegenPerHour() > 0 && powerSettings.getRegenIntervalMinutes() > 0) {
                long periodTicks = (long) powerSettings.getRegenIntervalMinutes() * 60L * 20L;
                double amountPerInterval = powerSettings.getRegenPerHour()
                        * (powerSettings.getRegenIntervalMinutes() / 60.0);
                final PowerService powerSvc = power;

                platform.getScheduler().runTimer(new Runnable() {
                    @Override public void run() {
                        for (me.lotusfx.hyperfactions.api.platform.PlatformPlayer p : platform.getOnlinePlayers()) {
                            try {
                                java.util.UUID id = p.getId();
                                double current = powerSvc.getPlayerPower(id);
                                double max = powerSvc.getMaxPlayerPower();
                                double updated = Math.min(max, current + amountPerInterval);
                                powerSvc.setPlayerPower(id, updated);
                            } catch (Exception ignored) {
                            }
                        }
                    }
                }, periodTicks, periodTicks);
            }

            // Play-minutes quest tracking (1 per minute per online player)
            platform.getScheduler().runTimer(new Runnable() {
                @Override public void run() {
                    me.lotusfx.hyperfactions.api.service.QuestService questSvc = quests;
                    if (questSvc == null) return;
                    for (me.lotusfx.hyperfactions.api.platform.PlatformPlayer p : platform.getOnlinePlayers()) {
                        try {
                            questSvc.track(p, me.lotusfx.hyperfactions.api.model.ObjectiveType.PLAY_MINUTES, "", 1);
                        } catch (Exception ignored) {
                        }
                    }
                }
            }, 1200L, 1200L); // 1 minute

            // War / shield ticks if available
            if (wars instanceof WarServiceImpl) {
                final WarServiceImpl warImpl = (WarServiceImpl) wars;
                platform.getScheduler().runTimer(new Runnable() {
                    @Override public void run() { warImpl.tick(); }
                }, 20L, 20L); // every second
            }
        } catch (Exception e) {
            logger.warning("Could not schedule periodic tasks: " + e.getMessage());
        }

        logger.info("HyperFactions core wired: 80+ commands, factions, claims, economy, quests,"
                + " upgrades, wars, sieges, shields, chests, GUIs, placeholders, leaderboards.");
        return commandService;
    }

    /**
     * Reload Settings snapshot + push into all services that expose reload hooks.
     */
    public static void reloadCoreSettings(Path dataDirectory, Logger logger) {
        if (apiInstance == null) return;
        if (!(apiInstance instanceof SimpleHyperFactions)) return;

        SimpleHyperFactions sf = (SimpleHyperFactions) apiInstance;
        CommandServices s = sf.getServices();

        Settings ns = loadSettings(dataDirectory, logger);
        s.settings = ns;

        if (s.factions instanceof FactionServiceImpl) ((FactionServiceImpl) s.factions).reload(ns);
        if (s.claims instanceof ClaimServiceImpl) ((ClaimServiceImpl) s.claims).reload(ns);
        if (s.power instanceof PowerServiceImpl) ((PowerServiceImpl) s.power).reload(ns);
        if (s.economy instanceof EconomyServiceImpl) ((EconomyServiceImpl) s.economy).reload(ns);
        if (s.quests instanceof QuestServiceImpl) ((QuestServiceImpl) s.quests).reload(ns);
        if (s.upgrades instanceof UpgradeServiceImpl) ((UpgradeServiceImpl) s.upgrades).reload(ns, dataDirectory);
        if (s.wars instanceof WarServiceImpl) ((WarServiceImpl) s.wars).reload(ns);
        if (s.shields instanceof ShieldServiceImpl) ((ShieldServiceImpl) s.shields).reload(ns);
        if (s.chat instanceof ChatServiceImpl) ((ChatServiceImpl) s.chat).reload(ns);
        if (s.permissions instanceof PermissionServiceImpl) ((PermissionServiceImpl) s.permissions).reload(ns);
        if (s.placeholders instanceof PlaceholderServiceImpl) ((PlaceholderServiceImpl) s.placeholders).reload(ns);
        if (s.homes != null) s.homes.reload(ns);
        if (s.warps != null) s.warps.reload(ns);
        if (s.gui instanceof me.lotusfx.hyperfactions.core.gui.GuiServiceImpl) {
            ((me.lotusfx.hyperfactions.core.gui.GuiServiceImpl) s.gui).reload(ns, dataDirectory);
        }

        logger.info("Core settings reloaded.");
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static Settings loadSettings(Path dataDirectory, Logger logger) {
        Path configFile = dataDirectory.resolve("config.yml");
        try {
            if (Files.exists(configFile)) {
                return new Settings(YamlConfig.load(configFile));
            }
        } catch (Exception e) {
            logger.warning("Could not load config.yml for Settings; using defaults: " + e.getMessage());
        }
        return new Settings(YamlConfig.empty());
    }

    /** Copy shipped resources into data folder if missing. */
    private static void extractResources(Path dataDirectory, Logger logger) {
        ClassLoader loader = CorePluginWiring.class.getClassLoader();
        try { Files.createDirectories(dataDirectory); } catch (IOException ignored) {}

        copy("commands.yml", dataDirectory.resolve("commands.yml"), loader, logger);
        copy("permissions.yml", dataDirectory.resolve("permissions.yml"), loader, logger);
        copy("quests.yml", dataDirectory.resolve("quests.yml"), loader, logger);
        copy("upgrades.yml", dataDirectory.resolve("upgrades.yml"), loader, logger);

        // menus
        String[] menus = {"main.yml", "faction.yml", "claims.yml"};
        for (String menu : menus) {
            copy("menus/" + menu, dataDirectory.resolve("menus").resolve(menu), loader, logger);
        }

        // language packs shipped by HyperFactions -> lang/
        String[] languages = {"en", "es", "fr", "de"};
        for (String code : languages) {
            copy("lang/" + code + ".yml", dataDirectory.resolve("lang").resolve(code + ".yml"), loader, logger);
        }
    }

    private static void copy(String resource, Path target, ClassLoader loader, Logger logger) {
        try {
            ResourceFiles.copyIfMissing(resource, target, loader, logger);
        } catch (Exception e) {
            logger.fine("Could not copy " + resource + ": " + e.getMessage());
        }
    }
}

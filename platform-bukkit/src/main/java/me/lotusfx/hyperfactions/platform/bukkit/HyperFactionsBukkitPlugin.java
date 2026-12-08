package me.lotusfx.hyperfactions.platform.bukkit;

import me.lotusfx.hyperfactions.platform.bukkit.event.BukkitEventBridge;
import me.lotusfx.hyperfactions.platform.bukkit.event.BukkitEventListeners;

import me.lotusfx.hyperfactions.core.update.UpdateChecker;

import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.api.storage.StorageType;
import me.lotusfx.hyperfactions.storage.SqlStorage;
import me.lotusfx.hyperfactions.storage.SqlStorageConfig;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.Executor;

/**
 * HyperFactions real plugin logic, loaded by {@link Bootstrap} after dependencies are ready.
 */
public class HyperFactionsBukkitPlugin {

    private static JavaPlugin instance;
    private static Platform platform;
    private static Storage storage;
    private static me.lotusfx.hyperfactions.api.event.EventBus eventBusField;
    private static BukkitEventBridge eventBridgeField;
    private static BukkitEventListeners eventListenersField;

    public static void enable(JavaPlugin plugin) {
        instance = plugin;

        plugin.getLogger().info("HyperFactions v" + plugin.getDescription().getVersion() + " starting on "
                + plugin.getServer().getName() + " " + plugin.getServer().getVersion());

        // Save default config (including database section)
        plugin.saveDefaultConfig();
        plugin.reloadConfig();

        // ---- Config update checking / migration ----
        try {
            boolean checkConfig = plugin.getConfig().getBoolean("update-checker.check-config-updates", true);
            boolean autoUpdateConfig = plugin.getConfig().getBoolean("update-checker.auto-update-config", false);
            if (checkConfig) {
                java.io.File configFile = new java.io.File(plugin.getDataFolder(), "config.yml");
                java.io.InputStream shipped = plugin.getResource("config.yml");
                if (shipped != null && configFile.exists()) {
                    ConfigUpdateChecker.check(configFile, shipped, plugin.getLogger(), autoUpdateConfig);
                    try { shipped.close(); } catch (Exception ignored) {}
                    plugin.reloadConfig();
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Config update check failed: " + e.getMessage());
        }

        // ---- Plugin update checker (GitHub Releases) ----
        try {
            if (plugin.getConfig().getBoolean("update-checker.enabled", false)) {
                schedulePluginUpdateCheck(plugin);
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Update check failed to start: " + e.getMessage());
        }

        // Initialize platform
        platform = new BukkitPlatform(plugin);

        // ---- Custom events + listeners + Adventure messaging ----
        try {
            me.lotusfx.hyperfactions.api.event.EventBus eventBus;
            me.lotusfx.hyperfactions.api.HyperFactions hf = me.lotusfx.hyperfactions.api.HyperFactionsProvider.getOrNull();
            if (hf != null && hf.getEvents() != null) {
                eventBus = hf.getEvents();
            } else {
                eventBus = new me.lotusfx.hyperfactions.core.event.EventBusImpl(plugin.getLogger());
            }
            eventBusField = eventBus;

            BukkitEventBridge eventBridge = new BukkitEventBridge(plugin, eventBus);
            eventBridge.register();
            eventBridgeField = eventBridge;

            BukkitEventListeners eventListeners = new BukkitEventListeners(plugin);
            eventListeners.register();
            eventListenersField = eventListeners;

            plugin.getLogger().info("Registered custom Bukkit events + listeners + Adventure messaging.");
        } catch (Exception e) {
            plugin.getLogger().warning("Event listener registration failed: " + e.getMessage());
        }

        // ---- Full core service wiring + complete command dispatcher ----
        if (storage != null && platform != null) {
            try {
                me.lotusfx.hyperfactions.api.event.EventBus bus = eventBusField;
                if (bus == null) {
                    bus = new me.lotusfx.hyperfactions.core.event.EventBusImpl(plugin.getLogger());
                    eventBusField = bus;
                }
                final JavaPlugin p = plugin;
                java.util.concurrent.Executor executor = runnable ->
                        p.getServer().getScheduler().runTaskAsynchronously(p, runnable);

                String version = plugin.getDescription().getVersion();
                CorePluginWiring.wire(platform, storage, bus,
                        plugin.getDataFolder().toPath(), version, executor, plugin.getLogger());
            } catch (Exception e) {
                plugin.getLogger().severe("Core service wiring failed: " + e.getMessage());
                e.printStackTrace();
            }
        }

        // Initialize storage from config.yml 'database' section
        try {
            storage = createStorage(plugin);
            plugin.getLogger().info("Database storage initialized: " + databaseTypeSummary(plugin));
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to initialize database storage: " + e.getMessage());
            e.printStackTrace();
        }

        plugin.getLogger().info("HyperFactions enabled successfully!");
    }

    public static void disable(JavaPlugin plugin) {
        plugin.getLogger().info("HyperFactions shutting down...");
        try {
            me.lotusfx.hyperfactions.api.HyperFactions api = CorePluginWiring.getApi();
            if (api != null) me.lotusfx.hyperfactions.api.HyperFactionsProvider.uninstall(api);
        } catch (Exception ignored) {
        }
        if (storage != null) {
            try {
                storage.close().join();
            } catch (Exception e) {
                plugin.getLogger().warning("Error closing storage: " + e.getMessage());
            }
        }
    }

    public static JavaPlugin getInstance() {
        return instance;
    }

    public static Platform getPlatform() {
        return platform;
    }

    public static Storage getStorage() {
        return storage;
    }

    public static me.lotusfx.hyperfactions.api.event.EventBus getEvents() {
        return eventBusField;
    }

    public static BukkitEventBridge getEventBridge() {
        return eventBridgeField;
    }

    public static BukkitEventListeners getEventListeners() {
        return eventListenersField;
    }

    // ------------------------------------------------------------------
    // Reload
    // ------------------------------------------------------------------

    /**
     * Reload config + re-run config-version checks/migration.
     * Also re-checks for plugin updates if update-checker.enabled.
     */
    public static void reload(JavaPlugin plugin) {
        if (plugin == null) return;

        plugin.reloadConfig();

        // Config update checking / migration
        try {
            boolean checkConfig = plugin.getConfig().getBoolean("update-checker.check-config-updates", true);
            boolean autoUpdateConfig = plugin.getConfig().getBoolean("update-checker.auto-update-config", false);
            if (checkConfig) {
                java.io.File configFile = new java.io.File(plugin.getDataFolder(), "config.yml");
                java.io.InputStream shipped = plugin.getResource("config.yml");
                if (shipped != null && configFile.exists()) {
                    ConfigUpdateChecker.check(configFile, shipped, plugin.getLogger(), autoUpdateConfig);
                    try { shipped.close(); } catch (Exception ignored) {}
                    plugin.reloadConfig();
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Config update check on reload failed: " + e.getMessage());
        }

        // Reload full core Settings snapshot + push into all services
        try {
            CorePluginWiring.reloadCoreSettings(plugin.getDataFolder().toPath(), plugin.getLogger());
        } catch (Exception e) {
            plugin.getLogger().warning("Core settings reload failed: " + e.getMessage());
        }

        // Re-check for plugin updates if enabled (one-shot for this reload)
        try {
            if (plugin.getConfig().getBoolean("update-checker.enabled", false)) {
                // schedule a one-shot re-check; repeating schedule (if any) keeps running
                final JavaPlugin p = plugin;
                final String repo = p.getConfig().getString("update-checker.repo", "lotusfx-lab/HyperFactions");
                final String currentVersion = p.getDescription().getVersion();
                p.getServer().getScheduler().runTaskAsynchronously(p, new Runnable() {
                    @Override
                    public void run() {
                        UpdateChecker.Result result = UpdateChecker.check(repo, currentVersion);
                        if (result.available) {
                            p.getLogger().warning("A new HyperFactions version is available! v"
                                    + result.latestVersion + (result.url == null || result.url.isEmpty()
                                    ? "" : " - " + result.url));
                        }
                    }
                });
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Update check on reload failed: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Update checker
    // ------------------------------------------------------------------

    private static void schedulePluginUpdateCheck(final JavaPlugin plugin) {
        final String repo = plugin.getConfig().getString("update-checker.repo", "lotusfx-lab/HyperFactions");
        final boolean notifyAdmins = plugin.getConfig().getBoolean("update-checker.notify-admins", true);
        final String currentVersion = plugin.getDescription().getVersion();

        Runnable check = new Runnable() {
            @Override
            public void run() {
                UpdateChecker.Result result = UpdateChecker.check(repo, currentVersion);
                if (result.error != null && !result.error.isEmpty()) {
                    plugin.getLogger().fine("Update check failed: " + result.error);
                    return;
                }
                if (result.available) {
                    String msg = "A new HyperFactions version is available! Current: v"
                            + result.currentVersion + "  Latest: v" + result.latestVersion;
                    String url = result.url == null ? "" : result.url;
                    plugin.getLogger().warning(msg + (url.isEmpty() ? "" : " - " + url));
                    plugin.getLogger().warning("Download: " + (url.isEmpty()
                            ? "https://github.com/" + repo + "/releases/latest" : url));

                    if (notifyAdmins) {
                        final String notice = "§6[HyperFactions] §eA new version is available! §fv"
                                + result.latestVersion + " §7(currently on v" + result.currentVersion + ")"
                                + (url.isEmpty() ? "" : " - " + url);
                        Runnable notify = new Runnable() {
                            @Override
                            public void run() {
                                for (org.bukkit.entity.Player p : plugin.getServer().getOnlinePlayers()) {
                                    if (p.isOp() || p.hasPermission("hyperfactions.admin")) {
                                        p.sendMessage(notice);
                                    }
                                }
                            }
                        };
                        try {
                            plugin.getServer().getScheduler().runTask(plugin, notify);
                        } catch (Exception ignored) {
                        }
                    }
                } else {
                    plugin.getLogger().info("HyperFactions is up to date.");
                }
            }
        };

        long checkIntervalHours = Math.max(1L, plugin.getConfig().getLong("update-checker.check-interval-hours", 24L));
        long periodTicks = checkIntervalHours * 20L * 60L * 60L; // hours -> ticks

        try {
            // First check immediately at startup; then re-check every check-interval-hours.
            plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, check, 0L, periodTicks);
        } catch (Exception e) {
            // Fall back to one-shot if repeating can't be scheduled
            try { plugin.getServer().getScheduler().runTaskAsynchronously(plugin, check); } catch (Exception ignored) {}
            plugin.getLogger().fine("Repeating update check unavailable: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Storage wiring
    // ------------------------------------------------------------------

    private static Storage createStorage(JavaPlugin plugin) {
        ConfigurationSection db = plugin.getConfig().getConfigurationSection("database");

        StorageType type = parseStorageType(db == null ? "sqlite" : db.getString("type", "sqlite"));

        String file = db == null ? "hyperfactions.db" : db.getString("file", "hyperfactions.db");
        String host = db == null ? "127.0.0.1" : db.getString("host", "127.0.0.1");
        int port = db == null ? -1 : db.getInt("port", type == StorageType.MYSQL ? 3306 : 5432);
        String databaseName = db == null ? "hyperfactions" : db.getString("database", "hyperfactions");
        String username = db == null ? "" : db.getString("username", "root");
        String password = db == null ? "" : db.getString("password", "");
        String tablePrefix = db == null ? "" : db.getString("table-prefix", "");

        int poolSize = db == null ? 8 : Math.max(1, db.getInt("pool-size", 8));
        long connectionTimeoutMs = db == null ? 10000L : Math.max(1000L, db.getLong("connection-timeout-ms", 10000L));
        boolean useSsl = db != null && db.getBoolean("use-ssl", false);

        // Resolve SQLite file relative to plugin data folder
        String sqliteFile = file;
        if (type == StorageType.SQLITE) {
            File f = new File(file);
            if (!f.isAbsolute()) {
                Path target = plugin.getDataFolder().toPath().resolve(file);
                File parent = target.getParent().toFile();
                if (!parent.exists()) parent.mkdirs();
                sqliteFile = target.toAbsolutePath().toString();
            }
        }

        SqlStorageConfig.Builder builder = SqlStorageConfig.builder(type)
                .sqliteFile(sqliteFile)
                .host(host == null ? "127.0.0.1" : host)
                .port(port)
                .database(databaseName == null ? "hyperfactions" : databaseName)
                .username(username == null ? "" : username)
                .password(password == null ? "" : password)
                .tablePrefix(tablePrefix == null ? "" : tablePrefix)
                .poolSize(poolSize)
                .connectionTimeoutMs(connectionTimeoutMs)
                .ssl(useSsl);

        final JavaPlugin p = plugin;
        Executor executor = runnable -> p.getServer().getScheduler().runTaskAsynchronously(p, runnable);

        SqlStorage sqlStorage = new SqlStorage(builder.build(), executor, plugin.getLogger());
        sqlStorage.initialize().join();
        return sqlStorage;
    }

    private static String databaseTypeSummary(JavaPlugin plugin) {
        ConfigurationSection db = plugin.getConfig().getConfigurationSection("database");
        return db == null ? "sqlite" : db.getString("type", "sqlite");
    }

    private static StorageType parseStorageType(String rawType) {
        if (rawType == null) return StorageType.SQLITE;
        String t = rawType.trim().toLowerCase(Locale.ROOT);
        switch (t) {
            case "mysql":
            case "mariadb":
                return StorageType.MYSQL;
            case "postgres":
            case "postgresql":
                return StorageType.POSTGRESQL;
            case "h2":
                return StorageType.H2;
            case "sqlite":
            default:
                return StorageType.SQLITE;
        }
    }
}

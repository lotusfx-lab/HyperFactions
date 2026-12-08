package me.lotusfx.hyperfactions.platform.bukkit;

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

    public static void enable(JavaPlugin plugin) {
        instance = plugin;

        plugin.getLogger().info("HyperFactions v1.0.0 starting on "
                + plugin.getServer().getName() + " " + plugin.getServer().getVersion());

        // Save default config (including database section)
        plugin.saveDefaultConfig();
        plugin.reloadConfig();

        // Initialize platform
        platform = new BukkitPlatform(plugin);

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

package me.lotusfx.hyperfactions.platform.bukkit;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Checks shipped config defaults against the server's existing config.yml.
 * Detects new keys introduced by plugin updates, warns, and can auto-merge them
 * while preserving the server owner's existing values.
 */
public final class ConfigUpdateChecker {

    private ConfigUpdateChecker() {
    }

    /**
     * @param configFile user's config.yml on disk
     * @param shippedDefault stream of shipped default config.yml from plugin jar
     * @param autoUpdate if true, backup + merge missing keys + bump version
     * @return number of newly detected keys
     */
    public static int check(File configFile, InputStream shippedDefault, Logger logger, boolean autoUpdate) {
        if (shippedDefault == null) return 0;
        if (configFile == null || !configFile.exists()) return 0;

        YamlConfiguration shipped = new YamlConfiguration();
        try (Reader reader = new InputStreamReader(shippedDefault, StandardCharsets.UTF_8)) {
            shipped.load(reader);
        } catch (Exception e) {
            logger.warning("Config update checker could not read shipped defaults: " + e.getMessage());
            return 0;
        }

        YamlConfiguration current = YamlConfiguration.loadConfiguration(configFile);

        int shippedVersion = shipped.getInt("config-version", 1);
        int userVersion = current.getInt("config-version", 0);

        List<String> addedKeys = new ArrayList<String>();

        // Clone current for inspection; mergeMissing will mutate 'current' in-memory
        mergeMissing(shipped, current, "", addedKeys);

        boolean versionBehind = shippedVersion > userVersion;
        boolean hasNewKeys = !addedKeys.isEmpty();

        if (!hasNewKeys && !versionBehind) {
            logger.info("Config check: config.yml is up to date (version " + userVersion + ").");
            return 0;
        }

        logger.info("Config update checker found " + addedKeys.size() + " new key(s);"
                + " config-version " + userVersion + " -> shipped " + shippedVersion + ".");

        int showMax = 20;
        for (int i = 0; i < addedKeys.size() && i < showMax; i++) {
            logger.info("  + " + addedKeys.get(i));
        }
        if (addedKeys.size() > showMax) {
            logger.info("  ... and " + (addedKeys.size() - showMax) + " more.");
        }

        if (autoUpdate) {
            try {
                // Backup original
                File backup = new File(configFile.getParentFile(),
                        "config.bak-v" + userVersion + ".yml");
                Files.copy(configFile.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
                logger.info("Backed up current config to " + backup.getName());

                current.set("config-version", shippedVersion);
                current.save(configFile);
                logger.info("Merged " + addedKeys.size() + " new key(s) into config.yml."
                        + " Your existing values were preserved. (A backup was created.)");
            } catch (Exception e) {
                logger.warning("Could not auto-update config.yml: " + e.getMessage());
                logger.info("To apply manually, review shipped defaults and add missing keys listed above.");
            }
        } else {
            logger.info("Auto-update is disabled. Review the new keys above, or enable"
                    + " update-checker.auto-update-config to merge them automatically (backed up first).");
        }

        return addedKeys.size();
    }

    /**
     * Recursively add keys present in shipped but missing in current. Existing values are NOT overwritten.
     */
    private static void mergeMissing(ConfigurationSection shipped, ConfigurationSection current,
                                     String path, List<String> addedKeys) {
        for (String key : shipped.getKeys(false)) {
            String childPath = path.isEmpty() ? key : path + "." + key;

            if (shipped.isConfigurationSection(key)) {
                ConfigurationSection shippedChild = shipped.getConfigurationSection(key);
                if (shippedChild == null) continue;

                ConfigurationSection currentChild = current.getConfigurationSection(key);
                if (currentChild == null) {
                    currentChild = current.createSection(key);
                }
                mergeMissing(shippedChild, currentChild, childPath, addedKeys);
            } else {
                if (!current.contains(key)) {
                    current.set(key, shipped.get(key));
                    addedKeys.add(childPath);
                }
            }
        }
    }
}

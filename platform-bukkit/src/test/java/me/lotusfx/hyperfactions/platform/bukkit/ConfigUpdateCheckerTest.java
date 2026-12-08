package me.lotusfx.hyperfactions.platform.bukkit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class ConfigUpdateCheckerTest {

    private static final Logger LOGGER = Logger.getLogger("test");

    private static InputStream stream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    @TempDir
    Path tempDir;

    @Test
    void noOpWhenConfigMissing() {
        File missing = tempDir.resolve("nope.yml").toFile();
        int added = ConfigUpdateChecker.check(missing, stream("a: 1"), LOGGER, true);
        assertEquals(0, added);
    }

    @Test
    void noOpWhenShippedDefaultMissing() throws Exception {
        File config = tempDir.resolve("config.yml").toFile();
        Files.write(config.toPath(), "a: 1".getBytes(StandardCharsets.UTF_8));
        int added = ConfigUpdateChecker.check(config, null, LOGGER, true);
        assertEquals(0, added);
    }

    @Test
    void upToDateWhenNothingNew() throws Exception {
        String shipped = "config-version: 1\ndatabase:\n  type: sqlite\n  file: db.db\n";
        File config = tempDir.resolve("config.yml").toFile();
        Files.write(config.toPath(), shipped.getBytes(StandardCharsets.UTF_8));

        int added = ConfigUpdateChecker.check(config, stream(shipped), LOGGER, true);
        assertEquals(0, added);
    }

    @Test
    void detectsNewKeysWithoutOverwriting() throws Exception {
        String shipped = "config-version: 1\ndatabase:\n  type: sqlite\n  file: hyperfactions.db\n  pool-size: 8\nupdate-checker:\n  enabled: true\n";
        String current = "config-version: 0\ndatabase:\n  type: mysql\n  file: custom.db\n";

        File config = tempDir.resolve("config.yml").toFile();
        Files.write(config.toPath(), current.getBytes(StandardCharsets.UTF_8));

        int added = ConfigUpdateChecker.check(config, stream(shipped), LOGGER, false);

        assertTrue(added >= 2, "new keys detected: " + added);

        String onDisk = new String(Files.readAllBytes(config.toPath()), StandardCharsets.UTF_8);
        assertTrue(onDisk.contains("mysql"), "existing type preserved");
        assertFalse(onDisk.contains("pool-size"), "not merged when autoUpdate=false");
    }

    @Test
    void autoUpdateMergesMissingPreservesExistingAndBacksUp() throws Exception {
        String shipped = "config-version: 1\ndatabase:\n  type: sqlite\n  file: hyperfactions.db\n  pool-size: 8\n  host: 127.0.0.1\nupdate-checker:\n  enabled: false\n";
        String current = "config-version: 0\ndatabase:\n  type: mysql\n  file: custom.db\n";

        File config = tempDir.resolve("config.yml").toFile();
        Files.write(config.toPath(), current.getBytes(StandardCharsets.UTF_8));

        int added = ConfigUpdateChecker.check(config, stream(shipped), LOGGER, true);
        assertTrue(added > 0);

        org.bukkit.configuration.file.YamlConfiguration saved =
                org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(config);

        assertEquals("mysql", saved.getString("database.type"));
        assertEquals("custom.db", saved.getString("database.file"));
        assertEquals(8, saved.getInt("database.pool-size"));
        assertEquals("127.0.0.1", saved.getString("database.host"));
        assertFalse(saved.getBoolean("update-checker.enabled"));
        assertEquals(1, saved.getInt("config-version"));

        File[] backups = tempDir.toFile().listFiles((dir, name) -> name.startsWith("config.bak-v"));
        assertNotNull(backups);
        assertTrue(backups.length >= 1, "backup created");
    }

    @Test
    void recursiveMergeOnlyAddsMissing() throws Exception {
        String shipped = "a:\n  x: 1\n  y: 2\nb: 3\n";
        String current = "a:\n  x: 99\nc: 4\n";

        File config = tempDir.resolve("config.yml").toFile();
        Files.write(config.toPath(), current.getBytes(StandardCharsets.UTF_8));

        ConfigUpdateChecker.check(config, stream(shipped), LOGGER, true);

        org.bukkit.configuration.file.YamlConfiguration saved =
                org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(config);

        assertEquals(99, saved.getInt("a.x"));
        assertEquals(2, saved.getInt("a.y"));
        assertEquals(3, saved.getInt("b"));
        assertEquals(4, saved.getInt("c"));
    }
}
package me.lotusfx.hyperfactions.core.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Copies bundled defaults into the plugin data directory without overwriting user files.
 */
public final class ResourceFiles {
    private ResourceFiles() {
    }

    public static void copyIfMissing(final String resource, final Path target,
                                     final ClassLoader loader, final Logger logger) {
        if (Files.exists(target)) {
            return;
        }
        try (InputStream in = loader.getResourceAsStream(resource)) {
            if (in == null) {
                return;
            }
            Files.createDirectories(target.getParent());
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            logger.log(Level.WARNING, "Could not extract bundled resource " + resource, exception);
        }
    }

    public static List<Path> yamlFiles(final Path directory, final Logger logger) {
        if (!Files.isDirectory(directory)) {
            return Collections.emptyList();
        }
        final List<Path> result = new ArrayList<>();
        try (java.util.stream.Stream<Path> stream = Files.list(directory)) {
            stream.filter(path -> path.getFileName().toString().endsWith(".yml")
                    || path.getFileName().toString().endsWith(".yaml"))
                    .sorted()
                    .forEach(result::add);
        } catch (IOException exception) {
            logger.log(Level.WARNING, "Could not list " + directory, exception);
        }
        return result;
    }
}

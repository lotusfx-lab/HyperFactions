package me.lotusfx.hyperfactions.core.text;

import me.lotusfx.hyperfactions.core.config.YamlConfig;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Loads the built-in language packs, applies server overrides from {@code lang/}, and
 * resolves keys with an automatic fallback to English.
 */
public final class LanguageManager {
    /** Codes shipped with the plugin, in display order. */
    public static final List<String> BUILT_IN = Collections.unmodifiableList(java.util.Arrays.asList(
            "en", "de", "es", "fr", "it", "pt_BR", "pl", "ru", "uk", "tr",
            "nl", "sv", "da", "fi", "cs", "sk", "hu", "ro", "ja", "ko", "zh_CN"));

    private final Map<String, Map<String, String>> languages = new LinkedHashMap<>();
    private final MessageRenderer renderer;
    private final Logger logger;
    private String defaultLanguage;
    private String fallbackLanguage;

    public LanguageManager(final MessageRenderer renderer, final Logger logger) {
        this.renderer = renderer;
        this.logger = logger;
        this.defaultLanguage = "en";
        this.fallbackLanguage = "en";
    }

    public void load(final Path dataDirectory, final String defaultLanguage,
                     final String fallbackLanguage) {
        this.defaultLanguage = normalizeCode(defaultLanguage);
        this.fallbackLanguage = normalizeCode(fallbackLanguage);
        languages.clear();
        for (final String code : BUILT_IN) {
            final Map<String, String> bundle = loadBundled(code);
            if (!bundle.isEmpty()) {
                languages.put(code, bundle);
            }
        }
        final Path langDirectory = dataDirectory.resolve("lang");
        try {
            Files.createDirectories(langDirectory);
        } catch (IOException exception) {
            logger.log(Level.WARNING, "Could not create language directory", exception);
        }
        for (final String code : BUILT_IN) {
            final Path target = langDirectory.resolve(code + ".yml");
            final Map<String, String> bundle = languages.get(code);
            if (!Files.exists(target) && bundle != null) {
                try {
                    Files.write(target, bundleAsYaml(code).getBytes(StandardCharsets.UTF_8));
                } catch (IOException exception) {
                    logger.log(Level.WARNING, "Could not write language file " + target, exception);
                }
            }
        }
        if (Files.isDirectory(langDirectory)) {
            try (java.util.stream.Stream<Path> files = Files.list(langDirectory)) {
                files.filter(path -> path.getFileName().toString().endsWith(".yml")).forEach(path -> {
                    final String fileName = path.getFileName().toString();
                    final String code = normalizeCode(fileName.substring(0, fileName.length() - 4));
                    final Map<String, String> override = loadFile(path);
                    if (override.isEmpty()) {
                        return;
                    }
                    final Map<String, String> merged = new LinkedHashMap<>();
                    final Map<String, String> bundled = languages.get(code);
                    if (bundled != null) {
                        merged.putAll(bundled);
                    }
                    merged.putAll(override);
                    languages.put(code, merged);
                });
            } catch (IOException exception) {
                logger.log(Level.WARNING, "Could not read language directory", exception);
            }
        }
        if (!languages.containsKey(this.defaultLanguage)) {
            logger.warning("Language " + this.defaultLanguage + " is not bundled; using en");
            this.defaultLanguage = "en";
        }
        if (!languages.containsKey(this.fallbackLanguage)) {
            this.fallbackLanguage = "en";
        }
        logger.info("Loaded " + languages.size() + " language packs (default " + this.defaultLanguage + ")");
    }

    public MessageRenderer getRenderer() {
        return renderer;
    }

    public String getDefaultLanguage() {
        return defaultLanguage;
    }

    public String getFallbackLanguage() {
        return fallbackLanguage;
    }

    public List<String> getLanguages() {
        return new ArrayList<>(languages.keySet());
    }

    public boolean hasLanguage(final String language) {
        return languages.containsKey(normalizeCode(language));
    }

    /** Resolves a server locale or player locale to a bundled code, or the default. */
    public String resolveCode(final String locale) {
        if (locale == null || locale.trim().isEmpty()) {
            return defaultLanguage;
        }
        final String normalized = normalizeCode(locale);
        if (languages.containsKey(normalized)) {
            return normalized;
        }
        final String base = normalized.split("_")[0].toLowerCase(Locale.ROOT);
        if (languages.containsKey(base)) {
            return base;
        }
        for (final String code : languages.keySet()) {
            if (code.toLowerCase(Locale.ROOT).equals(normalized.toLowerCase(Locale.ROOT))) {
                return code;
            }
        }
        return defaultLanguage;
    }

    public String raw(final String language, final String key) {
        final String code = resolveCode(language);
        final Map<String, String> primary = languages.get(code);
        if (primary != null && primary.containsKey(key)) {
            return primary.get(key);
        }
        final Map<String, String> fallback = languages.get(fallbackLanguage);
        if (fallback != null && fallback.containsKey(key)) {
            return fallback.get(key);
        }
        final Map<String, String> english = languages.get("en");
        if (english != null && english.containsKey(key)) {
            return english.get(key);
        }
        return key;
    }

    public String format(final String language, final String key,
                        final Map<String, String> placeholders) {
        String value = raw(language, key);
        if (placeholders != null) {
            for (final Map.Entry<String, String> entry : placeholders.entrySet()) {
                value = value.replace('%' + entry.getKey() + '%', entry.getValue())
                        .replace('{' + entry.getKey() + '}', entry.getValue());
            }
        }
        return renderer.render(value);
    }

    public List<String> formatLines(final String language, final String key,
                                    final Map<String, String> placeholders) {
        final List<String> result = new ArrayList<>();
        for (final String line : raw(language, key).split("\\n")) {
            result.add(formatLine(line, placeholders));
        }
        return result;
    }

    private String formatLine(final String line, final Map<String, String> placeholders) {
        String value = line;
        if (placeholders != null) {
            for (final Map.Entry<String, String> entry : placeholders.entrySet()) {
                value = value.replace('%' + entry.getKey() + '%', entry.getValue())
                        .replace('{' + entry.getKey() + '}', entry.getValue());
            }
        }
        return renderer.render(value);
    }

    public static String normalizeCode(final String code) {
        if (code == null || code.trim().isEmpty()) {
            return "en";
        }
        final String cleaned = code.trim().replace('-', '_');
        if (cleaned.equalsIgnoreCase("zh_cn") || cleaned.equalsIgnoreCase("zh")) {
            return "zh_CN";
        }
        if (cleaned.equalsIgnoreCase("pt_br") || cleaned.equalsIgnoreCase("pt")) {
            return "pt_BR";
        }
        final String base = cleaned.split("_")[0].toLowerCase(Locale.ROOT);
        for (final String builtIn : BUILT_IN) {
            if (builtIn.equalsIgnoreCase(base) || builtIn.equalsIgnoreCase(cleaned)) {
                return builtIn;
            }
        }
        return base;
    }

    private Map<String, String> loadBundled(final String code) {
        final String resource = "/lang/" + code + ".yml";
        try (InputStream in = LanguageManager.class.getResourceAsStream(resource)) {
            if (in == null) {
                return Collections.emptyMap();
            }
            return YamlConfig.load(in).flatten();
        } catch (IOException exception) {
            logger.log(Level.WARNING, "Could not load bundled language " + code, exception);
            return Collections.emptyMap();
        }
    }

    private Map<String, String> loadFile(final Path path) {
        try {
            return YamlConfig.load(path).flatten();
        } catch (IOException exception) {
            logger.log(Level.WARNING, "Could not load language file " + path, exception);
            return Collections.emptyMap();
        }
    }

    private String bundleAsYaml(final String code) {
        final StringBuilder builder = new StringBuilder();
        builder.append("# Hyper Factions language pack: ").append(code).append('\n')
                .append("# Keys missing here fall back to English.\n");
        for (final Map.Entry<String, String> entry : languages.get(code).entrySet()) {
            builder.append(entry.getKey()).append(": \"")
                    .append(entry.getValue().replace("\\", "\\\\").replace("\"", "\\\"")
                            .replace("\n", "\\n"))
                    .append("\"\n");
        }
        return builder.toString();
    }
}

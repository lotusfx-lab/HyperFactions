package me.lotusfx.hyperfactions.core.config;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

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

/**
 * Small typed wrapper around a safe SnakeYAML map. It intentionally exposes only read
 * operations; reload creates a new snapshot instead of mutating a live config.
 */
public final class YamlConfig {
    private final Map<String, Object> root;

    public YamlConfig(final Map<String, Object> root) {
        this.root = root == null ? Collections.emptyMap() : root;
    }

    public static YamlConfig empty() {
        return new YamlConfig(Collections.emptyMap());
    }

    public static YamlConfig load(final Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            return load(in);
        }
    }

    public static YamlConfig load(final InputStream in) {
        final LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        options.setMaxAliasesForCollections(50);
        final Object loaded = new Yaml(new SafeConstructor(options)).load(in);
        if (loaded == null) {
            return empty();
        }
        if (!(loaded instanceof Map)) {
            throw new ConfigException("YAML root must be a map");
        }
        @SuppressWarnings("unchecked")
        final Map<String, Object> map = (Map<String, Object>) loaded;
        return new YamlConfig(map);
    }

    public YamlConfig section(final String path) {
        final Object value = get(path);
        if (value instanceof Map) {
            @SuppressWarnings("unchecked")
            final Map<String, Object> map = (Map<String, Object>) value;
            return new YamlConfig(map);
        }
        return empty();
    }

    public boolean has(final String path) {
        return get(path) != null;
    }

    public Object get(final String path) {
        if (path == null || path.isEmpty()) {
            return root;
        }
        Object current = root;
        for (final String part : path.split("\\.")) {
            if (!(current instanceof Map)) {
                return null;
            }
            current = ((Map<?, ?>) current).get(part);
            if (current == null) {
                return null;
            }
        }
        return current;
    }

    public String getString(final String path, final String fallback) {
        final Object value = get(path);
        return value == null ? fallback : String.valueOf(value);
    }

    public boolean getBoolean(final String path, final boolean fallback) {
        final Object value = get(path);
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue() != 0;
        }
        if (value instanceof String) {
            return Boolean.parseBoolean(((String) value).trim());
        }
        return fallback;
    }

    public int getInt(final String path, final int fallback) {
        final Object value = get(path);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt(((String) value).trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    public long getLong(final String path, final long fallback) {
        final Object value = get(path);
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value instanceof String) {
            try {
                return Long.parseLong(((String) value).trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    public double getDouble(final String path, final double fallback) {
        final Object value = get(path);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String) {
            try {
                return Double.parseDouble(((String) value).trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    public List<?> getList(final String path) {
        final Object value = get(path);
        if (value instanceof List) {
            return Collections.unmodifiableList(new ArrayList<>((List<?>) value));
        }
        return Collections.emptyList();
    }

    public List<String> getStringList(final String path) {
        final Object value = get(path);
        if (value == null) {
            return Collections.emptyList();
        }
        if (value instanceof List) {
            final List<String> result = new ArrayList<>();
            for (final Object entry : (List<?>) value) {
                if (entry != null) {
                    result.add(String.valueOf(entry));
                }
            }
            return result;
        }
        final String raw = String.valueOf(value);
        if (raw.isEmpty()) {
            return Collections.emptyList();
        }
        final List<String> result = new ArrayList<>();
        for (final String part : raw.split(",")) {
            final String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    public Map<String, String> getStringMap(final String path) {
        final Object value = get(path);
        if (!(value instanceof Map)) {
            return Collections.emptyMap();
        }
        final Map<String, String> result = new LinkedHashMap<>();
        for (final Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
            result.put(String.valueOf(entry.getKey()), entry.getValue() == null ? "" : String.valueOf(entry.getValue()));
        }
        return result;
    }

    public Map<String, Double> getDoubleMap(final String path) {
        final Map<String, String> raw = getStringMap(path);
        final Map<String, Double> result = new LinkedHashMap<>();
        for (final Map.Entry<String, String> entry : raw.entrySet()) {
            try {
                result.put(entry.getKey(), Double.parseDouble(entry.getValue()));
            } catch (NumberFormatException ignored) {
                // Invalid entries are ignored; the validator reports them separately.
            }
        }
        return result;
    }

    public <E extends Enum<E>> E getEnum(final String path, final Class<E> type, final E fallback) {
        final String value = getString(path, null);
        if (value == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    /**
     * Flattens nested keys with dots. Lists become newline-delimited strings so language
     * files can store both single lines and multi-line help text.
     */
    public Map<String, String> flatten() {
        final Map<String, String> result = new LinkedHashMap<>();
        flattenInto("", root, result);
        return Collections.unmodifiableMap(result);
    }

    private static void flattenInto(final String prefix, final Object value, final Map<String, String> result) {
        if (value instanceof Map) {
            for (final Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                final String key = prefix.isEmpty() ? String.valueOf(entry.getKey()) : prefix + '.' + entry.getKey();
                flattenInto(key, entry.getValue(), result);
            }
            return;
        }
        if (value instanceof List) {
            final StringBuilder builder = new StringBuilder();
            for (final Object entry : (List<?>) value) {
                if (builder.length() > 0) {
                    builder.append('\n');
                }
                builder.append(entry);
            }
            result.put(prefix, builder.toString());
            return;
        }
        result.put(prefix, value == null ? "" : String.valueOf(value));
    }

    public static String readString(final Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }
}

package me.lotusfx.hyperfactions.core.util;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tiny builder for message placeholder maps.
 */
public final class Placeholders {
    private final Map<String, String> values = new LinkedHashMap<>();

    private Placeholders() {
    }

    public static Placeholders of() {
        return new Placeholders();
    }

    public static Placeholders of(final String... keysAndValues) {
        final Placeholders placeholders = new Placeholders();
        for (int i = 0; i + 1 < keysAndValues.length; i += 2) {
            placeholders.with(keysAndValues[i], keysAndValues[i + 1]);
        }
        return placeholders;
    }

    public Placeholders with(final String key, final Object value) {
        values.put(key, value == null ? "" : String.valueOf(value));
        return this;
    }

    public Map<String, String> build() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}

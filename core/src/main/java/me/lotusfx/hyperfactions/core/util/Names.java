package me.lotusfx.hyperfactions.core.util;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Validation shared by services and commands.
 */
public final class Names {
    private static final Pattern FACTION_NAME = Pattern.compile("^[A-Za-z0-9_]{1,32}$");
    private static final Pattern TAG = Pattern.compile("^[A-Za-z0-9]{1,8}$");
    private static final Pattern LANGUAGE = Pattern.compile("^[A-Za-z0-9_\\-]{2,12}$");

    private Names() {
    }

    public static boolean isValidFactionName(final String name, final int min, final int max) {
        if (name == null) {
            return false;
        }
        final String trimmed = name.trim();
        return trimmed.length() >= min && trimmed.length() <= max
                && FACTION_NAME.matcher(trimmed).matches()
                && !trimmed.equalsIgnoreCase("wilderness")
                && !trimmed.equalsIgnoreCase("warzone")
                && !trimmed.equalsIgnoreCase("safezone");
    }

    public static boolean isValidTag(final String tag, final int min, final int max) {
        if (tag == null) {
            return false;
        }
        final String trimmed = tag.trim();
        return trimmed.length() >= min && trimmed.length() <= max
                && TAG.matcher(trimmed).matches();
    }

    public static boolean isValidLanguage(final String language) {
        return language != null && LANGUAGE.matcher(language.trim()).matches();
    }

    public static String sanitize(final String input) {
        if (input == null) {
            return "";
        }
        return input.replace('\u00a7', '&').trim();
    }

    public static String lower(final String input) {
        return input == null ? "" : input.toLowerCase(Locale.ROOT);
    }
}

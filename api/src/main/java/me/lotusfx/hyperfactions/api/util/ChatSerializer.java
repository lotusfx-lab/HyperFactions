package me.lotusfx.hyperfactions.api.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

/**
 * Adventure chat serialization helpers.
 *
 * <p>Converts between Bukkit legacy chat formatting ({@code §} and {@code &} codes),
 * Adventure {@link Component}s, MiniMessage markup, plain text and legacy output.
 * All colors + styles supported by Bukkit chat are preserved where Adventure can render
 * them: {@code §0-§f}, {@code §k} obfuscated, {@code §l} bold, {@code §m} strikethrough,
 * {@code §n} underlined, {@code §o} italic, {@code §r} reset.</p>
 */
public final class ChatSerializer {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    /** Legacy section (§) serializer. */
    private static final LegacyComponentSerializer LEGACY_SECTION = LegacyComponentSerializer.legacySection();

    /** Legacy ampersand (&) serializer. */
    private static final LegacyComponentSerializer LEGACY_AMPERSAND = LegacyComponentSerializer.legacyAmpersand();

    private ChatSerializer() {
    }

    /**
     * Parse legacy Bukkit chat text into an Adventure component.
     * Both {@code §} and {@code &} color/style codes are accepted.
     *
     * @param message legacy-formatted text (may be null)
     * @return parsed component (never null)
     */
    public static Component fromBukkit(String message) {
        if (message == null || message.isEmpty()) return Component.empty();

        // Accept both '&' and '§' as legacy color markers
        String prepared = message.replace("&", "§");
        return LEGACY_SECTION.deserialize(prepared);
    }

    /**
     * Serialize an Adventure component to Bukkit legacy §-formatted text.
     */
    public static String toBukkit(Component component) {
        if (component == null) return "";
        return LEGACY_SECTION.serialize(component);
    }

    /**
     * Serialize an Adventure component to legacy &-formatted text.
     */
    public static String toBukkitAmpersand(Component component) {
        if (component == null) return "";
        return LEGACY_AMPERSAND.serialize(component);
    }

    /**
     * Parse MiniMessage markup into an Adventure component.
     */
    public static Component parseMiniMessage(String message) {
        if (message == null || message.isEmpty()) return Component.empty();
        return MINI_MESSAGE.deserialize(message);
    }

    /**
     * Serialize an Adventure component to MiniMessage markup.
     */
    public static String serializeMiniMessage(Component component) {
        if (component == null) return "";
        return MINI_MESSAGE.serialize(component);
    }

    /**
     * Build a component from plain (unformatted) text.
     */
    public static Component plain(String message) {
        return Component.text(message == null ? "" : message);
    }

    /**
     * Serialize a component to plain text (no formatting).
     */
    public static String toPlain(Component component) {
        if (component == null) return "";
        return net.kyori.adventure.text.serializer.plain.PlainComponentSerializer.plain().serialize(component);
    }

    /**
     * Convert legacy Bukkit §-formatted text to MiniMessage markup.
     */
    public static String legacyToMiniMessage(String message) {
        return serializeMiniMessage(fromBukkit(message));
    }

    /**
     * Convert MiniMessage markup to legacy Bukkit §-formatted text.
     */
    public static String miniMessageToLegacy(String message) {
        return toBukkit(parseMiniMessage(message));
    }
}

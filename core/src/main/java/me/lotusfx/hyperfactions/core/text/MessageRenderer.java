package me.lotusfx.hyperfactions.core.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Renders MiniMessage (optionally mixed with legacy {@code &} codes) into version-safe
 * legacy text. Players on 1.8-1.15 never see {@code §x} sequences; 1.16+ receives full
 * hex colors.
 *
 * <p>The core speaks legacy text to platforms on purpose: every supported server version
 * and every client understands it, while the authoring format stays expressive.</p>
 */
public final class MessageRenderer {
    private static final Pattern LEGACY = Pattern.compile(
            "(?i)[&\u00a7](#[0-9a-f]{6}|[0-9a-fk-or])");

    private static final LegacyComponentSerializer HEX = LegacyComponentSerializer.builder()
            .character('\u00a7')
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private static final LegacyComponentSerializer SECTION = LegacyComponentSerializer.legacySection();

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private final int minecraftMinor;

    public MessageRenderer(final int minecraftMinor) {
        this.minecraftMinor = minecraftMinor;
    }

    /**
     * Renders a message for the configured Minecraft version.
     */
    public String render(final String input) {
        final Component component = parse(input);
        return serialize(component);
    }

    /**
     * Renders without color codes, suitable for item names in older APIs.
     */
    public String plain(final String input) {
        return PLAIN.serialize(parse(input));
    }

    public Component parse(final String input) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        final String normalized = translateLegacy(input);
        return MiniMessage.builder().strict(false).build().deserialize(normalized);
    }

    public String serialize(final Component component) {
        if (minecraftMinor >= 16) {
            return HEX.serialize(component);
        }
        return SECTION.serialize(component);
    }

    /**
     * Turns legacy ampersand/section codes into MiniMessage tags so authors can mix both
     * styles. Hex codes become {@code <#rrggbb>} tags.
     */
    public static String translateLegacy(final String input) {
        final Matcher matcher = LEGACY.matcher(input);
        final StringBuffer buffer = new StringBuffer(input.length());
        while (matcher.find()) {
            final String code = matcher.group(1);
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(tagFor(code)));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    private static String tagFor(final String code) {
        if (code.startsWith("#")) {
            return "<#" + code.substring(1) + ">";
        }
        switch (Character.toLowerCase(code.charAt(0))) {
            case '0': return "<black>";
            case '1': return "<dark_blue>";
            case '2': return "<dark_green>";
            case '3': return "<dark_aqua>";
            case '4': return "<dark_red>";
            case '5': return "<dark_purple>";
            case '6': return "<gold>";
            case '7': return "<gray>";
            case '8': return "<dark_gray>";
            case '9': return "<blue>";
            case 'a': return "<green>";
            case 'b': return "<aqua>";
            case 'c': return "<red>";
            case 'd': return "<light_purple>";
            case 'e': return "<yellow>";
            case 'f': return "<white>";
            case 'k': return "<obfuscated>";
            case 'l': return "<bold>";
            case 'm': return "<strikethrough>";
            case 'n': return "<underlined>";
            case 'o': return "<italic>";
            case 'r': return "<reset>";
            default: return code;
        }
    }
}

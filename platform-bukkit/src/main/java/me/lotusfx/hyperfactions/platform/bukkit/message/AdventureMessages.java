package me.lotusfx.hyperfactions.platform.bukkit.message;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainComponentSerializer;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Adventure component messaging for the Bukkit adapter.
 * Sends MiniMessage / legacy / plain content as Adventure {@link Component}s,
 * serializing safely to legacy §-formatted text for older Bukkit/Spigot versions,
 * and uses Adventure titles, subtitles, action bars and broadcasts when supported.
 */
public final class AdventureMessages {

    /** MiniMessage serializer. */
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    /** Legacy section (§) serializer for Bukkit chat output. */
    private static final LegacyComponentSerializer LEGACY_SECTION = LegacyComponentSerializer.legacySection();

    /** Legacy ampersand (&) serializer. */
    private static final LegacyComponentSerializer LEGACY_AMPERSAND = LegacyComponentSerializer.legacyAmpersand();

    /** Plain text serializer. */
    private static final PlainComponentSerializer PLAIN = PlainComponentSerializer.plain();

    private AdventureMessages() {
    }

    // ------------------------------------------------------------------
    // Building components
    // ------------------------------------------------------------------

    /** Create a plain text component. */
    public static Component text(String message) {
        return Component.text(message == null ? "" : message);
    }

    /** Parse MiniMessage markup into a component. */
    public static Component miniMessage(String message) {
        if (message == null || message.isEmpty()) return Component.empty();
        return MINI_MESSAGE.deserialize(message);
    }

    /** Parse legacy §-formatted text into a component. */
    public static Component legacy(String message) {
        if (message == null || message.isEmpty()) return Component.empty();
        return LEGACY_SECTION.deserialize(message);
    }

    /** Parse legacy &-formatted text into a component. */
    public static Component legacyAmpersand(String message) {
        if (message == null || message.isEmpty()) return Component.empty();
        return LEGACY_AMPERSAND.deserialize(message);
    }

    // ------------------------------------------------------------------
    // Serializing
    // ------------------------------------------------------------------

    /** Serialize a component to legacy §-formatted text. */
    public static String serializeLegacy(Component component) {
        if (component == null) return "";
        return LEGACY_SECTION.serialize(component);
    }

    /** Serialize a component to legacy &-formatted text. */
    public static String serializeLegacyAmpersand(Component component) {
        if (component == null) return "";
        return LEGACY_AMPERSAND.serialize(component);
    }

    /** Serialize a component to plain text. */
    public static String serializePlain(Component component) {
        if (component == null) return "";
        return PLAIN.serialize(component);
    }

    /** Serialize a component to MiniMessage markup. */
    public static String serializeMiniMessage(Component component) {
        if (component == null) return "";
        return MINI_MESSAGE.serialize(component);
    }

    // ------------------------------------------------------------------
    // Sending messages
    // ------------------------------------------------------------------

    /** Send an Adventure component message. */
    public static void send(CommandSender target, Component component) {
        if (target == null || component == null) return;
        sendLegacy(target, serializeLegacy(component));
    }

    /** Send MiniMessage markup. */
    public static void sendMiniMessage(CommandSender target, String message) {
        send(target, miniMessage(message));
    }

    /** Send legacy §-formatted text (via Adventure round trip). */
    public static void sendLegacy(CommandSender target, String legacyText) {
        if (target == null) return;
        String out = legacyText == null ? "" : legacyText;
        // Prefer native Adventure audience if available (Paper/Fabric), fall back to Bukkit legacy
        try {
            java.lang.reflect.Method sendMessage = target.getClass().getMethod("sendMessage", Component.class);
            sendMessage.invoke(target, legacy(out));
            return;
        } catch (Exception ignored) {
        }
        target.sendMessage(out);
    }

    /** Send plain text. */
    public static void sendPlain(CommandSender target, String message) {
        send(target, text(message));
    }

    /** Broadcast an Adventure component to all players + console. */
    public static void broadcast(Component component) {
        if (component == null) return;
        String legacyText = serializeLegacy(component);
        try {
            java.lang.reflect.Method broadcastMessage = Bukkit.class.getMethod("broadcastMessage", String.class);
            broadcastMessage.invoke(null, legacyText);
        } catch (Exception e) {
            Bukkit.broadcastMessage(legacyText);
        }
    }

    /** Broadcast MiniMessage markup. */
    public static void broadcastMiniMessage(String message) {
        broadcast(miniMessage(message));
    }

    // ------------------------------------------------------------------
    // Titles
    // ------------------------------------------------------------------

    /** Send a full-screen title + subtitle with tick timings (20 ticks = 1 second). */
    public static void title(Player player, Component title, Component subtitle,
                             int fadeInTicks, int stayTicks, int fadeOutTicks) {
        if (player == null) return;
        Component safeTitle = title == null ? Component.empty() : title;
        Component safeSubtitle = subtitle == null ? Component.empty() : subtitle;

        // Try Adventure native title first
        try {
            net.kyori.adventure.title.Title adventureTitle = net.kyori.adventure.title.Title.title(
                    safeTitle, safeSubtitle,
                    net.kyori.adventure.title.Title.Times.times(
                            java.time.Duration.ofMillis(fadeInTicks * 50L),
                            java.time.Duration.ofMillis(stayTicks * 50L),
                            java.time.Duration.ofMillis(fadeOutTicks * 50L)));
            java.lang.reflect.Method showTitle = player.getClass().getMethod("showTitle", net.kyori.adventure.title.Title.class);
            showTitle.invoke(player, adventureTitle);
            return;
        } catch (Exception ignored) {
        }

        // Try Bukkit 5-arg title
        String legacyTitle = serializeLegacy(safeTitle);
        String legacySubtitle = serializeLegacy(safeSubtitle);
        try {
            java.lang.reflect.Method sendTitle5 = player.getClass().getMethod(
                    "sendTitle", String.class, String.class, int.class, int.class, int.class);
            sendTitle5.invoke(player, legacyTitle, legacySubtitle, fadeInTicks, stayTicks, fadeOutTicks);
            return;
        } catch (Exception ignored) {
        }

        // Fall back to Bukkit 2-arg title
        try {
            player.sendTitle(legacyTitle, legacySubtitle);
        } catch (Exception ignored) {
        }
    }

    /** Send title + subtitle with sensible defaults (10 / 50 / 10 ticks). */
    public static void title(Player player, Component title, Component subtitle) {
        title(player, title, subtitle, 10, 50, 10);
    }

    /** Send title only. */
    public static void title(Player player, Component title) {
        title(player, title, Component.empty(), 10, 50, 10);
    }

    /** Send MiniMessage title + subtitle. */
    public static void titleMiniMessage(Player player, String title, String subtitle,
                                        int fadeInTicks, int stayTicks, int fadeOutTicks) {
        title(player, miniMessage(title), miniMessage(subtitle), fadeInTicks, stayTicks, fadeOutTicks);
    }

    /** Send MiniMessage title + subtitle with defaults. */
    public static void titleMiniMessage(Player player, String title, String subtitle) {
        title(player, miniMessage(title), miniMessage(subtitle));
    }

    /** Send Adventure {@link net.kyori.adventure.title.Title}. */
    public static void title(Player player, net.kyori.adventure.title.Title title) {
        if (player == null || title == null) return;
        try {
            java.lang.reflect.Method showTitle = player.getClass().getMethod("showTitle", net.kyori.adventure.title.Title.class);
            showTitle.invoke(player, title);
            return;
        } catch (Exception ignored) {
        }
        // Fall back
        Component t = title.title();
        Component s = title.subtitle();
        int fadeIn = (int) (title.times().fadeIn().toMillis() / 50L);
        int stay = (int) (title.times().stay().toMillis() / 50L);
        int fadeOut = (int) (title.times().fadeOut().toMillis() / 50L);
        title(player, t, s, fadeIn, stay, fadeOut);
    }

    /** Clear any currently shown title + subtitle. */
    public static void clearTitle(Player player) {
        if (player == null) return;
        try {
            java.lang.reflect.Method clearTitle = player.getClass().getMethod("clearTitle");
            clearTitle.invoke(player);
            return;
        } catch (Exception ignored) {
        }
        try {
            player.sendTitle("", "");
        } catch (Exception ignored) {
        }
    }

    /** Reset title timing + clear. */
    public static void resetTitle(Player player) {
        if (player == null) return;
        try {
            java.lang.reflect.Method resetTitle = player.getClass().getMethod("resetTitle");
            resetTitle.invoke(player);
            return;
        } catch (Exception ignored) {
        }
        clearTitle(player);
    }

    // ------------------------------------------------------------------
    // Action bar
    // ------------------------------------------------------------------

    /** Send an action bar component. */
    public static void actionBar(Player player, Component component) {
        if (player == null) return;
        Component safe = component == null ? Component.empty() : component;

        // Adventure native
        try {
            java.lang.reflect.Method sendActionBar = player.getClass().getMethod("sendActionBar", Component.class);
            sendActionBar.invoke(player, safe);
            return;
        } catch (Exception ignored) {
        }

        // Bukkit sendActionBar(String)
        try {
            java.lang.reflect.Method sendActionBar = player.getClass().getMethod("sendActionBar", String.class);
            sendActionBar.invoke(player, serializeLegacy(safe));
            return;
        } catch (Exception ignored) {
        }

        // Fall back: send as regular message
        player.sendMessage(serializeLegacy(safe));
    }

    /** Send MiniMessage action bar. */
    public static void actionBarMiniMessage(Player player, String message) {
        actionBar(player, miniMessage(message));
    }

    /** Send legacy action bar. */
    public static void actionBarLegacy(Player player, String message) {
        actionBar(player, legacy(message));
    }
}

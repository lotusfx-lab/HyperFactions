package me.lotusfx.hyperfactions.api.util;

import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChatSerializerTest {

    @Test
    void fromBukkitAcceptsAmpersandAndSection() {
        Component a = ChatSerializer.fromBukkit("&aHello");
        Component b = ChatSerializer.fromBukkit("§aHello");
        assertEquals(ChatSerializer.serializeMiniMessage(a), ChatSerializer.serializeMiniMessage(b));
    }

    @Test
    void colorsAndStylesRoundTrip() {
        String legacy = "&aGreen&l Bold&r&cRed&m Strike&n Underline&o Italic&k Obfuscated&f Reset&0 Black";
        Component component = ChatSerializer.fromBukkit(legacy);
        String serialized = ChatSerializer.toBukkit(component);

        assertTrue(serialized.contains("§a"), "green §a");        // §a
        assertTrue(serialized.contains("§l"), "bold §l");         // §l
        assertTrue(serialized.contains("§c"), "red §c");          // §c
        assertTrue(serialized.contains("§m"), "strike §m");       // §m
        assertTrue(serialized.contains("§n"), "underline §n");    // §n
        assertTrue(serialized.contains("§o"), "italic §o");       // §o
        assertTrue(serialized.contains("§k"), "obfuscated §k");   // §k
        assertTrue(serialized.contains("§0"), "black §0");        // §0
    }

    @Test
    void resetWorks() {
        Component component = ChatSerializer.fromBukkit("&aHello&rWorld");
        String serialized = ChatSerializer.toBukkit(component);
        assertTrue(serialized.contains("§aHello"));                 // §aHello
        // After reset, no lingering §a before World
        int resetIdx = serialized.indexOf("World");
        String beforeWorld = serialized.substring(0, resetIdx);
        int resetMarker = beforeWorld.lastIndexOf("§r");            // §r
        int lastColor = beforeWorld.lastIndexOf("§a");              // §a
        assertTrue(resetMarker >= 0, "reset §r emitted");
        assertTrue(resetMarker > lastColor, "reset after color");
    }

    @Test
    void miniMessageRoundTrip() {
        Component component = ChatSerializer.parseMiniMessage("<green><bold>Hello</bold></green>");
        String legacy = ChatSerializer.toBukkit(component);
        assertTrue(legacy.contains("§a"));                          // §a
        assertTrue(legacy.contains("§l"));                          // §l
        assertTrue(legacy.contains("Hello"));

        String mm = ChatSerializer.serializeMiniMessage(component);
        assertTrue(mm.contains("green"));
        assertTrue(mm.contains("bold"));
    }

    @Test
    void legacyToMiniMessageAndBack() {
        String mm = ChatSerializer.legacyToMiniMessage("&6Gold&r plain");
        assertTrue(mm.contains("gold") || mm.contains("#"), "color tag"); // MiniMessage <gold>
        String legacy = ChatSerializer.miniMessageToLegacy(mm);
        assertTrue(legacy.contains("§6") || legacy.contains("§e"), "gold output"); // §6
    }

    @Test
    void plainRoundTrip() {
        Component component = ChatSerializer.plain("Just text");
        assertEquals("Just text", ChatSerializer.toPlain(component));
    }

    @Test
    void nullSafe() {
        assertEquals(Component.empty(), ChatSerializer.fromBukkit(null));
        assertEquals(Component.empty(), ChatSerializer.fromBukkit(""));
        assertEquals("", ChatSerializer.toBukkit(null));
        assertEquals("", ChatSerializer.serializeMiniMessage(null));
        assertEquals(Component.empty(), ChatSerializer.parseMiniMessage(null));
        assertEquals(Component.empty(), ChatSerializer.parseMiniMessage(""));
    }
}

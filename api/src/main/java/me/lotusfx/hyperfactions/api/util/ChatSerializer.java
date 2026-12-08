package me.lotusfx.hyperfactions.api.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class ChatSerializer {

    private static final MiniMessage miniMessage = MiniMessage.miniMessage();

    public static Component fromBukkit(String message) {
        if (message == null || message.isEmpty()) {
            return Component.text("");
        }
        String adv = message;
        adv = adv.replace("&", "§");
        adv = adv.replace("§0", "<black>");
        adv = adv.replace("§1", "<dark_blue>");
        adv = adv.replace("§2", "<dark_green>");
        adv = adv.replace("§3", "<dark_aqua>");
        adv = adv.replace("§4", "<dark_red>");
        adv = adv.replace("§5", "<dark_purple>");
        adv = adv.replace("§6", "<gold>");
        adv = adv.replace("§7", "<gray>");
        adv = adv.replace("§8", "<dark_gray>");
        adv = adv.replace("§9", "<blue>");
        adv = adv.replace("§a", "<green>");
        adv = adv.replace("§b", "<aqua>");
        adv = adv.replace("§c", "<red>");
        adv = adv.replace("§d", "<light_purple>");
        adv = adv.replace("§e", "<yellow>");
        adv = adv.replace("§f", "<white>");
        adv = adv.replace("§k", "<obfuscated>");
        adv = adv.replace("&l", "<bold>");
        adv = adv.replace("&o", "<italic>");
        adv = adv.replace("&r", "<reset>");
        return miniMessage.deserialize(adv);
    }

    public static String toBukkit(Component component) {
        if (component == null) {
            return "";
        }
        String serialized = component.toString();
        String result = serialized;
        result = result.replace("<black>", "§0");
        result = result.replace("<dark_blue>", "§1");
        result = result.replace("<dark_green>", "§2");
        result = result.replace("<dark_aqua>", "§3");
        result = result.replace("<dark_red>", "§4");
        result = result.replace("<dark_purple>", "§5");
        result = result.replace("<gold>", "§6");
        result = result.replace("<gray>", "§7");
        result = result.replace("<dark_gray>", "§8");
        result = result.replace("<blue>", "§9");
        result = result.replace("<green>", "§a");
        result = result.replace("<aqua>", "§b");
        result = result.replace("<red>", "§c");
        result = result.replace("<light_purple>", "§d");
        result = result.replace("<yellow>", "§e");
        result = result.replace("<white>", "§f");
        result = result.replace("<obfuscated>", "§k");
        result = result.replace("<bold>", "&l");
        result = result.replace("<italic>", "&o");
        result = result.replace("<reset>", "&r");
        result = result.replaceAll("<[^>]*>", "");
        return result;
    }

    public static Component parseMiniMessage(String message) {
        if (message == null || message.isEmpty()) {
            return Component.text("");
        }
        return miniMessage.deserialize(message);
    }
}
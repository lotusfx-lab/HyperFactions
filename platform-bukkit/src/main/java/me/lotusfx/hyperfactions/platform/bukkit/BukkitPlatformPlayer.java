package me.lotusfx.hyperfactions.platform.bukkit;

import me.lotusfx.hyperfactions.api.model.Location;
import me.lotusfx.hyperfactions.api.model.StoredItem;
import me.lotusfx.hyperfactions.api.platform.CommandSource;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;
import java.util.UUID;

/**
 * Bukkit player adapter.
 */
public class BukkitPlatformPlayer implements PlatformPlayer {

    private final Player player;

    public BukkitPlatformPlayer(Player player) {
        this.player = player;
    }

    @Override
    public UUID getId() {
        return player.getUniqueId();
    }

    @Override
    public String getName() {
        return player.getName();
    }

    @Override
    public String getDisplayName() {
        return player.getDisplayName();
    }

    @Override
    public boolean isOnline() {
        return player.isOnline();
    }

    @Override
    public String getLocale() {
        // Spigot 1.8.8 doesn't have getLocale; try reflection, fall back to en_US
        try {
            java.lang.reflect.Method m = player.getClass().getMethod("getLocale");
            Object result = m.invoke(player);
            return result != null ? result.toString() : "en_US";
        } catch (Exception e) {
            return "en_US";
        }
    }

    @Override
    public Location getLocation() {
        org.bukkit.Location loc = player.getLocation();
        return Location.of(
                loc.getWorld().getName(),
                loc.getX(),
                loc.getY(),
                loc.getZ()
        );
    }

    @Override
    public String getWorld() {
        return player.getWorld().getName();
    }

    @Override
    public void sendMessage(String legacyText) {
        player.sendMessage(legacyText);
    }

    @Override
    public void sendActionBar(String legacyText) {
        // Spigot 1.8.8 doesn't have sendActionBar - fall back to regular message
        try {
            // Try to call sendActionBar if it exists
            java.lang.reflect.Method m = player.getClass().getMethod("sendActionBar", String.class);
            m.invoke(player, legacyText);
        } catch (Exception e) {
            player.sendMessage(legacyText);
        }
    }

    @Override
    public void sendTitle(String title, String subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks) {
        // Spigot 1.8.8 only has 2-arg sendTitle; try 5-arg if available
        try {
            java.lang.reflect.Method m = player.getClass().getMethod("sendTitle", String.class, String.class, int.class, int.class, int.class);
            m.invoke(player, title, subtitle, fadeInTicks, stayTicks, fadeOutTicks);
        } catch (Exception e) {
            try {
                player.sendTitle(title, subtitle);
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void playSound(String sound, float volume, float pitch) {
        try {
            org.bukkit.Sound soundEnum = org.bukkit.Sound.valueOf(sound.toUpperCase().replace(".", "_").replace(":", "_"));
            player.playSound(player.getLocation(), soundEnum, volume, pitch);
        } catch (IllegalArgumentException e) {
            // Sound not found - silently ignore
        }
    }

    @Override
    public void teleport(Location location) {
        org.bukkit.World world = Bukkit.getWorld(location.getWorld());
        if (world == null) return;
        org.bukkit.Location target = new org.bukkit.Location(world, location.getX(), location.getY(), location.getZ());
        player.teleport(target);
    }

    @Override
    public void giveItem(StoredItem item) {
        if (item == null) return;
        try {
            Material mat = Material.valueOf(item.getMaterial().toUpperCase().replace(".", "_").replace(":", "_"));
            ItemStack stack = new ItemStack(mat, item.getAmount());
            
            // Add basic metadata if available
            if (item.getDisplayName() != null && !item.getDisplayName().isEmpty()) {
                org.bukkit.inventory.meta.ItemMeta meta = stack.getItemMeta();
                if (meta != null) {
                    meta.setDisplayName(item.getDisplayName());
                    stack.setItemMeta(meta);
                }
            }
            
            player.getInventory().addItem(stack);
        } catch (IllegalArgumentException e) {
            // Unknown material - silently ignore
        }
    }

    @Override
    public void giveExperience(int amount) {
        player.giveExp(amount);
    }

    @Override
    public boolean performCommand(String command) {
        return player.performCommand(command);
    }

    @Override
    public boolean hasPermission(String permission) {
        return player.hasPermission(permission);
    }

    @Override
    public boolean isOp() {
        return player.isOp();
    }

    // PlatformPlayer inherits isPlayer()=true and getPlayer()=Optional.of(this)
}
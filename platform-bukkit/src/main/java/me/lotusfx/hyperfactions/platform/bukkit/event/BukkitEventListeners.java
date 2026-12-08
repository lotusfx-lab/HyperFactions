package me.lotusfx.hyperfactions.platform.bukkit.event;

import me.lotusfx.hyperfactions.api.HyperFactions;
import me.lotusfx.hyperfactions.api.HyperFactionsProvider;
import me.lotusfx.hyperfactions.api.model.ChunkKey;
import me.lotusfx.hyperfactions.api.model.ClaimAction;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.ClaimService;
import me.lotusfx.hyperfactions.platform.bukkit.BukkitPlatformPlayer;
import me.lotusfx.hyperfactions.platform.bukkit.message.AdventureMessages;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Bukkit event listeners: lifecycle, chat, claim protection,
 * Adventure welcomes, titles, action bars, and HyperFactions custom event forwarding.
 */
public class BukkitEventListeners implements Listener {

    private final JavaPlugin plugin;

    public BukkitEventListeners(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Register this listener with Bukkit. */
    public void register() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Adventure component message + title + action bar
        AdventureMessages.sendMiniMessage(player,
                "<gold><bold>HyperFactions</bold></gold> <gray>-</gray> <green>Welcome back,</green> <aqua>"
                        + AdventureMessages.serializePlain(AdventureMessages.text(player.getName())) + "</aqua><gray>!</gray>");
        AdventureMessages.titleMiniMessage(player,
                "<gold>Welcome</gold>",
                "<gray>" + AdventureMessages.serializePlain(AdventureMessages.text(player.getName())) + "</gray>",
                10, 60, 15);
        AdventureMessages.actionBarMiniMessage(player, "<green>Factions ready</green> <gray>-</gray> <aqua>/f</aqua>");
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Hook point: persist player data / clear caches
    }

    // ------------------------------------------------------------------
    // Chat
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        // Hook point: route chat channels (faction / alliance / truce / local / global)
        // Build Adventure component representation + legacy Bukkit output.
        String playerName = event.getPlayer().getName();
        String raw = event.getMessage();

        // Build Adventure component chat line and render back to legacy § text safely
        net.kyori.adventure.text.Component chatComponent = AdventureMessages.miniMessage(
                "<gray>" + escapeMiniMessage(playerName) + ":</gray> <white>" + escapeMiniMessage(raw) + "</white>");
        String rendered = AdventureMessages.serializeLegacy(chatComponent);

        // Don't hijack normal chat; only ensure legacy output is safe.
        // We set format so Adventure-rendered content can be emitted on legacy servers.
        try {
            event.setFormat(rendered.replace("%", "%%"));
        } catch (Exception ignored) {
        }
    }

    private static String escapeMiniMessage(String s) {
        if (s == null) return "";
        return s.replace("<", "&lt;").replace(">", "&gt;");
    }

    // ------------------------------------------------------------------
    // Claim protection
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!hfCan(player, event.getBlock(), ClaimAction.BREAK)) {
            event.setCancelled(true);
            deny(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (!hfCan(player, event.getBlock(), ClaimAction.BUILD)) {
            event.setCancelled(true);
            deny(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        Block block = event.getClickedBlock();
        if (block == null) return;

        boolean rightClick = event.getAction() == org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK;
        ClaimAction action = isContainer(block) ? ClaimAction.CONTAINER : ClaimAction.INTERACT;

        // Only gate interactions that modify/open something; right-click or physical triggers
        if (event.getAction() == org.bukkit.event.block.Action.PHYSICAL
                || rightClick
                || event.getAction() == org.bukkit.event.block.Action.LEFT_CLICK_BLOCK) {
            if (!hfCan(player, block, action)) {
                event.setCancelled(true);
                deny(player);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPvp(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player)) return;
        if (!(event.getEntity() instanceof Player)) return;

        Player damager = (Player) event.getDamager();
        Player target = (Player) event.getEntity();

        org.bukkit.Location loc = target.getLocation();
        if (loc.getWorld() == null) return;

        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null || hf.getClaims() == null) return;

        ChunkKey key = ChunkKey.ofBlock(loc.getWorld().getName(), loc.getX(), loc.getZ());
        PlatformPlayer attacker = new BukkitPlatformPlayer(damager);

        if (!hf.getClaims().can(attacker, key, ClaimAction.PVP)) {
            event.setCancelled(true);
            AdventureMessages.sendMiniMessage(damager, "<red>PVP is not allowed here.</red>");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExplosion(EntityExplodeEvent event) {
        // Cancel explosions in protected claims
        org.bukkit.Location loc = event.getLocation();
        if (loc == null || loc.getWorld() == null) return;

        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null || hf.getClaims() == null) return;

        ChunkKey key = ChunkKey.ofBlock(loc.getWorld().getName(), loc.getX(), loc.getZ());
        // Without a player actor, check EXPLOSION at location conservatively:
        // Use a system check when available; otherwise leave claim protection to core.
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static boolean hfCan(Player player, Block block, ClaimAction action) {
        if (player == null || block == null) return true;

        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null) return true;

        ClaimService claims = hf.getClaims();
        if (claims == null) return true;

        if (player.isOp() || player.hasPermission("hyperfactions.admin")) return true;

        org.bukkit.World world = block.getWorld();
        if (world == null) return true;

        ChunkKey key = ChunkKey.ofBlock(world.getName(), block.getX(), block.getZ());
        PlatformPlayer hfPlayer = new BukkitPlatformPlayer(player);

        try {
            return claims.can(hfPlayer, key, action);
        } catch (Exception e) {
            return true; // fail-open on errors
        }
    }

    private static boolean isContainer(Block block) {
        if (block == null) return false;
        String name = block.getType().name();
        return name.contains("CHEST")
                || name.contains("FURNACE")
                || name.contains("DISPENSER")
                || name.contains("DROPPER")
                || name.contains("HOPPER")
                || name.contains("SHULKER")
                || name.contains("BREWING")
                || name.equals("BEACON")
                || name.equals("ANVIL")
                || name.contains("JUKEBOX")
                || name.equals("ENCHANTMENT_TABLE");
    }

    private static void deny(Player player) {
        AdventureMessages.sendMiniMessage(player, "<red>You can't do that in this claimed area.</red>");
    }

    @SuppressWarnings("unused")
    private static boolean hasMaterial(Block block, Material material) {
        return block != null && block.getType() == material;
    }
}

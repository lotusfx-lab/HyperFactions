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
    // Power + Quests
    // ------------------------------------------------------------------

    @EventHandler
    public void onPlayerDeath(org.bukkit.event.entity.PlayerDeathEvent event) {
        Player victimBukkit = event.getEntity();
        Player killerBukkit = victimBukkit.getKiller();

        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null) return;

        PlatformPlayer victim = new BukkitPlatformPlayer(victimBukkit);
        PlatformPlayer killer = killerBukkit == null ? null : new BukkitPlatformPlayer(killerBukkit);

        // Power adjustments
        try {
            if (hf.getPower() != null) hf.getPower().onPlayerDeath(victim, killer);
        } catch (Exception ignored) {
        }

        // Quests
        try {
            if (killer != null && hf.getQuests() != null) {
                hf.getQuests().track(killer, me.lotusfx.hyperfactions.api.model.ObjectiveType.KILL_PLAYER,
                        victimBukkit.getName(), 1);
            }
        } catch (Exception ignored) {
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMobDeath(org.bukkit.event.entity.EntityDeathEvent event) {
        if (event instanceof org.bukkit.event.entity.PlayerDeathEvent) return; // player handled separately
        if (event.getEntity() instanceof Player) return;
        if (event.getEntity().getKiller() == null) return;

        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null || hf.getQuests() == null) return;

        PlatformPlayer killer = new BukkitPlatformPlayer(event.getEntity().getKiller());
        String target = event.getEntity().getType().name();

        try {
            hf.getQuests().track(killer, me.lotusfx.hyperfactions.api.model.ObjectiveType.KILL_MOB, target, 1);
        } catch (Exception ignored) {
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreakQuest(BlockBreakEvent event) {
        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null || hf.getQuests() == null) return;
        if (event.isCancelled()) return;

        PlatformPlayer player = new BukkitPlatformPlayer(event.getPlayer());
        String target = event.getBlock().getType().name();

        try {
            hf.getQuests().track(player, me.lotusfx.hyperfactions.api.model.ObjectiveType.MINE_BLOCK, target, 1);
        } catch (Exception ignored) {
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlaceQuest(BlockPlaceEvent event) {
        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null || hf.getQuests() == null) return;

        PlatformPlayer player = new BukkitPlatformPlayer(event.getPlayer());
        String target = event.getBlock().getType().name();

        try {
            hf.getQuests().track(player, me.lotusfx.hyperfactions.api.model.ObjectiveType.PLACE_BLOCK, target, 1);
        } catch (Exception ignored) {
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraftItem(org.bukkit.event.inventory.CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null || hf.getQuests() == null) return;

        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;

        PlatformPlayer player = new BukkitPlatformPlayer((Player) event.getWhoClicked());
        String target = event.getCurrentItem().getType().name();
        int amount = Math.max(1, event.getCurrentItem().getAmount());

        try {
            hf.getQuests().track(player, me.lotusfx.hyperfactions.api.model.ObjectiveType.CRAFT_ITEM, target, amount);
        } catch (Exception ignored) {
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFishItem(org.bukkit.event.player.PlayerFishEvent event) {
        if (event.getState() != org.bukkit.event.player.PlayerFishEvent.State.CAUGHT_FISH) return;
        if (event.getCaught() == null) return;
        if (!(event.getCaught() instanceof org.bukkit.entity.Item)) return;

        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null || hf.getQuests() == null) return;

        org.bukkit.inventory.ItemStack caughtItem = ((org.bukkit.entity.Item) event.getCaught()).getItemStack();
        if (caughtItem == null || caughtItem.getType() == Material.AIR) return;

        PlatformPlayer player = new BukkitPlatformPlayer(event.getPlayer());
        String target = caughtItem.getType().name();
        int amount = Math.max(1, caughtItem.getAmount());

        try {
            hf.getQuests().track(player, me.lotusfx.hyperfactions.api.model.ObjectiveType.FISH_ITEM, target, amount);
        } catch (Exception ignored) {
        }
    }

    /** Travel-blocks quest tracking piggybacked on movement listener. */
    public static void trackTravel(Player player, org.bukkit.Location from, org.bukkit.Location to) {
        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null || hf.getQuests() == null || player == null) return;
        if (from == null || to == null) return;

        // approximate distance in blocks
        int dx = Math.abs(to.getBlockX() - from.getBlockX());
        int dy = Math.abs(to.getBlockY() - from.getBlockY());
        int dz = Math.abs(to.getBlockZ() - from.getBlockZ());
        long distance = dx + dy + dz;
        if (distance <= 0) return;

        try {
            hf.getQuests().track(new BukkitPlatformPlayer(player),
                    me.lotusfx.hyperfactions.api.model.ObjectiveType.TRAVEL_BLOCKS, "", distance);
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------------
    // Explosions
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        filterExplosion(event.getLocation(), event.blockList());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(org.bukkit.event.block.BlockExplodeEvent event) {
        filterExplosion(event.getBlock().getLocation(), event.blockList());
    }

    private void filterExplosion(org.bukkit.Location origin, java.util.List<Block> blocks) {
        if (blocks == null || blocks.isEmpty()) return;

        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null || hf.getClaims() == null) return;

        // Remove protected blocks in claimed chunks
        blocks.removeIf(block -> !explosionAllowedAt(block));
    }

    private static boolean explosionAllowedAt(Block block) {
        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null || hf.getClaims() == null || block == null) return true;

        org.bukkit.World world = block.getWorld();
        if (world == null) return true;

        ChunkKey key = ChunkKey.ofBlock(world.getName(), block.getX(), block.getZ());
        java.util.Optional<me.lotusfx.hyperfactions.api.model.Claim> claimOpt = hf.getClaims().getClaim(key);
        if (!claimOpt.isPresent()) return true; // wilderness

        me.lotusfx.hyperfactions.api.model.Claim claim = claimOpt.get();
        me.lotusfx.hyperfactions.api.model.FlagState flag = claim.getFlag(
                me.lotusfx.hyperfactions.api.model.ClaimFlag.EXPLOSIONS);
        return flag.resolvesTo(false); // default protected in claimed areas
    }

    // ------------------------------------------------------------------
    // Fire spread
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFireSpread(org.bukkit.event.block.BlockSpreadEvent event) {
        if (event.getSource() == null) return;

        boolean sourceFire = event.getSource().getType() == Material.FIRE;
        boolean newFire = event.getNewState() != null && event.getNewState().getType() == Material.FIRE;
        if (!sourceFire && !newFire) return;

        if (flagDenied(event.getBlock(), me.lotusfx.hyperfactions.api.model.ClaimFlag.FIRE_SPREAD)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFireBurn(org.bukkit.event.block.BlockBurnEvent event) {
        if (flagDenied(event.getBlock(), me.lotusfx.hyperfactions.api.model.ClaimFlag.FIRE_SPREAD)) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------
    // Mob griefing
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobGriefing(org.bukkit.event.entity.EntityChangeBlockEvent event) {
        if (event.getEntity() instanceof Player) return; // player handled separately
        if (flagDenied(event.getBlock(), me.lotusfx.hyperfactions.api.model.ClaimFlag.MOB_GRIEFING)) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------
    // Spawning
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCreatureSpawn(org.bukkit.event.entity.CreatureSpawnEvent event) {
        org.bukkit.entity.LivingEntity entity = event.getEntity();
        if (entity == null) return;

        org.bukkit.Location loc = event.getLocation();
        if (loc == null || loc.getWorld() == null) return;

        ChunkKey key = ChunkKey.ofBlock(loc.getWorld().getName(), loc.getX(), loc.getZ());
        me.lotusfx.hyperfactions.api.model.ClaimFlag flag;

        if (entity instanceof org.bukkit.entity.Animals) {
            flag = me.lotusfx.hyperfactions.api.model.ClaimFlag.ANIMAL_SPAWNING;
        } else if (entity instanceof org.bukkit.entity.Monster) {
            flag = me.lotusfx.hyperfactions.api.model.ClaimFlag.MONSTER_SPAWNING;
        } else {
            return;
        }

        if (flagDeniedAt(key, flag)) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------
    // Entry & Teleport
    // ------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerMove(org.bukkit.event.player.PlayerMoveEvent event) {
        org.bukkit.Location from = event.getFrom();
        org.bukkit.Location to = event.getTo();
        if (from == null || to == null) return;
        if (from.getWorld() == null || to.getWorld() == null) return;

        // Quest: travel blocks
        trackTravel(event.getPlayer(), from, to);

        ChunkKey fromKey = ChunkKey.ofBlock(from.getWorld().getName(), from.getX(), from.getZ());
        ChunkKey toKey = ChunkKey.ofBlock(to.getWorld().getName(), to.getX(), to.getZ());
        if (fromKey.equals(toKey)) return;

        Player player = event.getPlayer();
        if (player.isOp() || player.hasPermission("hyperfactions.admin")) return;

        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null || hf.getClaims() == null) return;

        PlatformPlayer hfPlayer = new BukkitPlatformPlayer(player);
        try {
            if (!hf.getClaims().can(hfPlayer, toKey, ClaimAction.ENTRY)) {
                event.setCancelled(true);
                AdventureMessages.sendMiniMessage(player, "<red>You can't enter this claimed area.</red>");
            }
        } catch (Exception ignored) {
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerTeleport(org.bukkit.event.player.PlayerTeleportEvent event) {
        org.bukkit.Location to = event.getTo();
        if (to == null || to.getWorld() == null) return;

        Player player = event.getPlayer();
        if (player.isOp() || player.hasPermission("hyperfactions.admin")) return;

        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null || hf.getClaims() == null) return;

        ChunkKey toKey = ChunkKey.ofBlock(to.getWorld().getName(), to.getX(), to.getZ());
        PlatformPlayer hfPlayer = new BukkitPlatformPlayer(player);

        try {
            if (!hf.getClaims().can(hfPlayer, toKey, ClaimAction.TELEPORT)) {
                event.setCancelled(true);
                AdventureMessages.sendMiniMessage(player, "<red>You can't teleport into this claimed area.</red>");
            }
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------------
    // Flag helpers
    // ------------------------------------------------------------------

    private static boolean flagDenied(Block block, me.lotusfx.hyperfactions.api.model.ClaimFlag flag) {
        if (block == null) return false;
        org.bukkit.World world = block.getWorld();
        if (world == null) return false;
        ChunkKey key = ChunkKey.ofBlock(world.getName(), block.getX(), block.getZ());
        return flagDeniedAt(key, flag);
    }

    private static boolean flagDeniedAt(ChunkKey key, me.lotusfx.hyperfactions.api.model.ClaimFlag flag) {
        HyperFactions hf = HyperFactionsProvider.getOrNull();
        if (hf == null || hf.getClaims() == null || key == null || flag == null) return false;

        java.util.Optional<me.lotusfx.hyperfactions.api.model.Claim> claimOpt = hf.getClaims().getClaim(key);
        if (!claimOpt.isPresent()) return false; // wilderness not protected

        me.lotusfx.hyperfactions.api.model.Claim claim = claimOpt.get();
        me.lotusfx.hyperfactions.api.model.FlagState state = claim.getFlag(flag);
        return !state.resolvesTo(true); // default protected in claimed areas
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

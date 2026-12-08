package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionHome;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRole;
import me.lotusfx.hyperfactions.api.model.Location;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.ActionResult;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.api.service.OperationResult;
import me.lotusfx.hyperfactions.api.service.UpgradeService;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.core.config.Settings;
import me.lotusfx.hyperfactions.core.text.MessageService;
import me.lotusfx.hyperfactions.core.util.Placeholders;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Named faction homes with warmup, cooldown and upgrade-based slot limits.
 */
public final class HomeServiceImpl {
    private final Platform platform;
    private final Storage storage;
    private final FactionService factions;
    private final UpgradeService upgrades;
    private final MessageService messages;
    private final Executor executor;
    private final Logger logger;
    private volatile Settings settings;
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public HomeServiceImpl(final Platform platform, final Storage storage,
                           final FactionService factions, final UpgradeService upgrades,
                           final MessageService messages, final Settings settings,
                           final Executor executor, final Logger logger) {
        this.platform = platform;
        this.storage = storage;
        this.factions = factions;
        this.upgrades = upgrades;
        this.messages = messages;
        this.settings = settings;
        this.executor = executor;
        this.logger = logger;
    }

    public void reload(final Settings settings) {
        this.settings = settings;
    }

    public List<FactionHome> getHomes(final UUID factionId) {
        try {
            return storage.homes().findByFaction(factionId).join();
        } catch (CompletionException exception) {
            logger.log(Level.WARNING, "Could not load homes", exception.getCause());
            return new ArrayList<>();
        }
    }

    public Optional<FactionHome> find(final UUID factionId, final String name) {
        for (final FactionHome home : getHomes(factionId)) {
            if (home.getName().equalsIgnoreCase(name)) {
                return Optional.of(home);
            }
        }
        return Optional.empty();
    }

    public CompletableFuture<ActionResult<FactionHome>> set(final PlatformPlayer player,
                                                            final String name,
                                                            final Location location) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<Faction> faction = factions.getByPlayer(player.getId());
            if (!faction.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            final Optional<FactionMember> member = factions.getMember(player.getId());
            if (!member.isPresent() || !member.get().getRole().atLeast(
                    settings.getPermissions().requiredFor("sethome", FactionRole.OFFICER))) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final String clean = name == null || name.trim().isEmpty() ? "home" : name.trim();
            if (!clean.matches("^[A-Za-z0-9_-]{1,16}$")) {
                return ActionResult.failure(OperationResult.INVALID_NAME);
            }
            final List<FactionHome> homes = getHomes(faction.get().getId());
            final int max = settings.getFactions().getBaseHomes()
                    + (int) Math.floor(upgrades.getEffect(faction.get().getId(), "home-slots"));
            final Optional<FactionHome> existing = homes.stream()
                    .filter(home -> home.getName().equalsIgnoreCase(clean)).findFirst();
            if (!existing.isPresent() && homes.size() >= max) {
                return ActionResult.failure(OperationResult.LIMIT_REACHED);
            }
            final FactionHome home = new FactionHome(existing.map(FactionHome::getId)
                    .orElseGet(UUID::randomUUID), faction.get().getId(), clean, location,
                    player.getId(), Instant.now());
            try {
                storage.homes().save(home).join();
                return ActionResult.success(home);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not save home", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    public CompletableFuture<ActionResult<Void>> delete(final PlatformPlayer player, final String name) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<Faction> faction = factions.getByPlayer(player.getId());
            if (!faction.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            final Optional<FactionMember> member = factions.getMember(player.getId());
            if (!member.isPresent() || !member.get().getRole().atLeast(
                    settings.getPermissions().requiredFor("sethome", FactionRole.OFFICER))) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final Optional<FactionHome> home = find(faction.get().getId(), name);
            if (!home.isPresent()) {
                return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
            }
            try {
                storage.homes().delete(home.get().getId()).join();
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not delete home", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    public CompletableFuture<ActionResult<Void>> teleport(final PlatformPlayer player, final String name) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<Faction> faction = factions.getByPlayer(player.getId());
            if (!faction.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            final Optional<FactionHome> home = find(faction.get().getId(), name);
            if (!home.isPresent()) {
                return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
            }
            final long now = System.currentTimeMillis();
            final long until = cooldowns.getOrDefault(player.getId(), 0L);
            if (until > now) {
                return ActionResult.failure(OperationResult.COOLDOWN);
            }
            final int warmup = settings.getFactions().getHomeWarmupSeconds();
            if (warmup > 0) {
                messages.send(player, "home.warmup", Placeholders.of("name", home.get().getName(),
                        "seconds", String.valueOf(warmup)).build());
                platform.getScheduler().runLater(() -> {
                    if (!player.isOnline()) {
                        return;
                    }
                    player.teleport(home.get().getLocation());
                    cooldowns.put(player.getId(), System.currentTimeMillis()
                            + settings.getFactions().getHomeCooldownSeconds() * 1000L);
                    messages.send(player, "home.teleported", Placeholders.of(
                            "name", home.get().getName()).build());
                }, warmup * 20L);
            } else {
                player.teleport(home.get().getLocation());
                cooldowns.put(player.getId(), System.currentTimeMillis()
                        + settings.getFactions().getHomeCooldownSeconds() * 1000L);
            }
            return ActionResult.success();
        }, executor);
    }
}

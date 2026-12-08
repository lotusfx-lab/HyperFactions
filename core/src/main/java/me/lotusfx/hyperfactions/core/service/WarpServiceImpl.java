package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRole;
import me.lotusfx.hyperfactions.api.model.Money;
import me.lotusfx.hyperfactions.api.model.Warp;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.ActionResult;
import me.lotusfx.hyperfactions.api.service.EconomyService;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.api.service.OperationResult;
import me.lotusfx.hyperfactions.api.service.UpgradeService;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.core.config.Settings;
import me.lotusfx.hyperfactions.core.text.MessageService;
import me.lotusfx.hyperfactions.core.util.PasswordHasher;
import me.lotusfx.hyperfactions.core.util.Placeholders;

import java.math.BigDecimal;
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
 * Faction warps with optional passwords, teleport warmup and upgrade-based slots.
 */
public final class WarpServiceImpl {
    private final Platform platform;
    private final Storage storage;
    private final FactionService factions;
    private final UpgradeService upgrades;
    private final EconomyService economy;
    private final MessageService messages;
    private final Executor executor;
    private final Logger logger;
    private volatile Settings settings;
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public WarpServiceImpl(final Platform platform, final Storage storage,
                           final FactionService factions, final UpgradeService upgrades,
                           final EconomyService economy, final MessageService messages,
                           final Settings settings, final Executor executor, final Logger logger) {
        this.platform = platform;
        this.storage = storage;
        this.factions = factions;
        this.upgrades = upgrades;
        this.economy = economy;
        this.messages = messages;
        this.settings = settings;
        this.executor = executor;
        this.logger = logger;
    }

    public void reload(final Settings settings) {
        this.settings = settings;
    }

    public List<Warp> getWarps(final UUID factionId) {
        try {
            return storage.warps().findByFaction(factionId).join();
        } catch (CompletionException exception) {
            logger.log(Level.WARNING, "Could not load warps", exception.getCause());
            return new ArrayList<>();
        }
    }

    public Optional<Warp> find(final UUID factionId, final String name) {
        for (final Warp warp : getWarps(factionId)) {
            if (warp.getName().equalsIgnoreCase(name)) {
                return Optional.of(warp);
            }
        }
        return Optional.empty();
    }

    public CompletableFuture<ActionResult<Warp>> set(final PlatformPlayer player, final String name,
                                                     final String password) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<Faction> faction = factions.getByPlayer(player.getId());
            if (!faction.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            final Optional<FactionMember> member = factions.getMember(player.getId());
            if (!member.isPresent() || !member.get().getRole().atLeast(
                    settings.getPermissions().requiredFor("setwarp", FactionRole.OFFICER))) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final String clean = name == null || name.trim().isEmpty() ? "warp" : name.trim();
            if (!clean.matches("^[A-Za-z0-9_-]{1,16}$")) {
                return ActionResult.failure(OperationResult.INVALID_NAME);
            }
            final List<Warp> warps = getWarps(faction.get().getId());
            final Optional<Warp> existing = warps.stream()
                    .filter(warp -> warp.getName().equalsIgnoreCase(clean)).findFirst();
            final int max = settings.getFactions().getBaseWarps()
                    + (int) Math.floor(upgrades.getEffect(faction.get().getId(), "warp-slots"));
            if (!existing.isPresent() && warps.size() >= max) {
                return ActionResult.failure(OperationResult.LIMIT_REACHED);
            }
            final Warp warp = Warp.builder()
                    .factionId(faction.get().getId())
                    .name(clean)
                    .location(player.getLocation())
                    .passwordHash(password == null || password.isEmpty() ? null
                            : PasswordHasher.hash(password))
                    .cost(BigDecimal.valueOf(settings.getEconomy().getWarpCost().doubleValue()))
                    .createdBy(player.getId())
                    .createdAt(existing.map(Warp::getCreatedAt).orElseGet(Instant::now))
                    .build();
            try {
                storage.warps().save(warp).join();
                return ActionResult.success(warp);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not save warp", exception.getCause());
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
                    settings.getPermissions().requiredFor("delwarp", FactionRole.OFFICER))) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final Optional<Warp> warp = find(faction.get().getId(), name);
            if (!warp.isPresent()) {
                return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
            }
            try {
                storage.warps().delete(faction.get().getId(), warp.get().getName()).join();
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not delete warp", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    public CompletableFuture<ActionResult<Void>> teleport(final PlatformPlayer player, final String name,
                                                          final String password) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<Faction> faction = factions.getByPlayer(player.getId());
            if (!faction.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            final Optional<Warp> found = find(faction.get().getId(), name);
            if (!found.isPresent()) {
                return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
            }
            final Warp warp = found.get();
            if (warp.isPasswordProtected() && !PasswordHasher.verify(password, warp.getPasswordHash())) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final long now = System.currentTimeMillis();
            if (cooldowns.getOrDefault(player.getId(), 0L) > now) {
                return ActionResult.failure(OperationResult.COOLDOWN);
            }
            final Money cost = Money.of(settings.getEconomy().getWarpCost(),
                    settings.getEconomy().getCurrency());
            if (cost.isPositive()) {
                final ActionResult<?> payment = economy.withdraw(AccountType.PLAYER,
                        player.getId().toString(), cost, "warp", player.getId()).join();
                if (!payment.isSuccess()) {
                    return ActionResult.failure(payment.getResult());
                }
            }
            final int warmup = settings.getFactions().getWarpWarmupSeconds();
            if (warmup > 0) {
                messages.send(player, "warp.warmup", Placeholders.of("name", warp.getName(),
                        "seconds", String.valueOf(warmup)).build());
                platform.getScheduler().runLater(() -> {
                    if (!player.isOnline()) {
                        return;
                    }
                    player.teleport(warp.getLocation());
                    cooldowns.put(player.getId(), System.currentTimeMillis()
                            + settings.getFactions().getWarpCooldownSeconds() * 1000L);
                    messages.send(player, "warp.teleported", Placeholders.of(
                            "name", warp.getName()).build());
                }, warmup * 20L);
            } else {
                player.teleport(warp.getLocation());
                cooldowns.put(player.getId(), System.currentTimeMillis()
                        + settings.getFactions().getWarpCooldownSeconds() * 1000L);
            }
            return ActionResult.success();
        }, executor);
    }
}

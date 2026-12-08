package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.ChunkKey;
import me.lotusfx.hyperfactions.api.model.Claim;
import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRole;
import me.lotusfx.hyperfactions.api.model.Money;
import me.lotusfx.hyperfactions.api.model.Siege;
import me.lotusfx.hyperfactions.api.model.SiegeState;
import me.lotusfx.hyperfactions.api.model.War;
import me.lotusfx.hyperfactions.api.model.WarState;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.ActionResult;
import me.lotusfx.hyperfactions.api.service.ClaimService;
import me.lotusfx.hyperfactions.api.service.EconomyService;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.api.service.OperationResult;
import me.lotusfx.hyperfactions.api.service.ShieldService;
import me.lotusfx.hyperfactions.api.service.WarService;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.core.config.Settings;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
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
 * War declarations, score tracking and siege capture. A scheduled tick advances active
 * sieges and closes expired wars.
 */
public final class WarServiceImpl implements WarService {
    private final Platform platform;
    private final Storage storage;
    private final FactionService factions;
    private final ClaimService claims;
    private final ShieldService shields;
    private final EconomyService economy;
    private final Executor executor;
    private final Logger logger;
    private volatile Settings settings;

    private final Map<UUID, War> wars = new ConcurrentHashMap<>();
    private final Map<UUID, Siege> sieges = new ConcurrentHashMap<>();
    private final Map<ChunkKey, UUID> siegeByClaim = new ConcurrentHashMap<>();

    public WarServiceImpl(final Platform platform, final Storage storage, final FactionService factions,
                          final ClaimService claims, final ShieldService shields,
                          final EconomyService economy, final Settings settings,
                          final Executor executor, final Logger logger) {
        this.platform = platform;
        this.storage = storage;
        this.factions = factions;
        this.claims = claims;
        this.shields = shields;
        this.economy = economy;
        this.settings = settings;
        this.executor = executor;
        this.logger = logger;
    }

    public void reload(final Settings settings) {
        this.settings = settings;
    }

    public void load() {
        wars.clear();
        sieges.clear();
        siegeByClaim.clear();
        try {
            for (final War war : storage.wars().findAll().join()) {
                wars.put(war.getId(), war);
            }
            for (final Siege siege : storage.sieges().findAll().join()) {
                sieges.put(siege.getId(), siege);
                if (siege.getState() == SiegeState.ACTIVE) {
                    siegeByClaim.put(siege.getClaim(), siege.getId());
                }
            }
        } catch (CompletionException exception) {
            logger.log(Level.WARNING, "Could not load wars", exception.getCause());
        }
    }

    @Override
    public CompletableFuture<ActionResult<War>> declare(final PlatformPlayer player,
                                                        final UUID targetFactionId) {
        return CompletableFuture.supplyAsync(() -> {
            if (!settings.getWars().isEnabled()) {
                return ActionResult.failure(OperationResult.DISABLED);
            }
            final Optional<Faction> attacker = factions.getByPlayer(player.getId());
            final Optional<Faction> defender = factions.getById(targetFactionId);
            if (!attacker.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            if (!defender.isPresent()) {
                return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
            }
            if (attacker.get().getId().equals(targetFactionId)) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final Optional<FactionMember> member = factions.getMember(player.getId());
            final FactionRole required = settings.getPermissions().requiredFor("war", FactionRole.LEADER);
            if (!member.isPresent() || !member.get().getRole().atLeast(required)) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            if (activeWarBetween(attacker.get().getId(), targetFactionId).isPresent()) {
                return ActionResult.failure(OperationResult.AT_WAR);
            }
            final Money cost = Money.of(settings.getWars().getDeclareCost(),
                    settings.getEconomy().getCurrency());
            if (cost.isPositive()) {
                final ActionResult<?> payment = economy.withdraw(AccountType.FACTION,
                        attacker.get().getId().toString(), cost, "war-declare", player.getId()).join();
                if (!payment.isSuccess()) {
                    return ActionResult.failure(payment.getResult());
                }
            }
            final Instant now = Instant.now();
            final War war = War.builder()
                    .attackerId(attacker.get().getId())
                    .defenderId(targetFactionId)
                    .state(WarState.ACTIVE)
                    .startedAt(now)
                    .endsAt(now.plusSeconds(settings.getWars().getDurationHours() * 3600L))
                    .reason("Declared by " + player.getName())
                    .build();
            try {
                storage.wars().save(war).join();
                wars.put(war.getId(), war);
                if (settings.getWars().isBreakShieldOnWar()) {
                    shields.breakShield(targetFactionId, "war declared by " + attacker.get().getName());
                }
                return ActionResult.success(war);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not declare war", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> end(final UUID warId, final UUID winnerFactionId) {
        return CompletableFuture.supplyAsync(() -> {
            final War war = wars.get(warId);
            if (war == null) {
                return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
            }
            if (war.getState() == WarState.ENDED || war.getState() == WarState.CANCELLED) {
                return ActionResult.failure(OperationResult.AT_WAR);
            }
            final War ended = war.toBuilder()
                    .state(WarState.ENDED)
                    .winnerId(winnerFactionId)
                    .build();
            try {
                storage.wars().save(ended).join();
                wars.put(warId, ended);
                if (winnerFactionId != null) {
                    economy.deposit(AccountType.FACTION, winnerFactionId.toString(),
                            Money.of(settings.getWars().getWinnerReward(),
                                    settings.getEconomy().getCurrency()),
                            "war-reward", null);
                }
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not end war", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public Optional<War> getWar(final UUID warId) {
        return Optional.ofNullable(wars.get(warId));
    }

    @Override
    public List<War> getActiveWars() {
        final List<War> result = new ArrayList<>();
        for (final War war : wars.values()) {
            if (war.getState() == WarState.ACTIVE || war.getState() == WarState.DECLARED) {
                result.add(war);
            }
        }
        return Collections.unmodifiableList(result);
    }

    @Override
    public CompletableFuture<ActionResult<Siege>> startSiege(final PlatformPlayer player,
                                                             final ChunkKey key) {
        return CompletableFuture.supplyAsync(() -> {
            if (!settings.getWars().isEnabled() || !settings.getWars().isSiegeEnabled()) {
                return ActionResult.failure(OperationResult.DISABLED);
            }
            final Optional<Faction> attacker = factions.getByPlayer(player.getId());
            if (!attacker.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            final Optional<Claim> claim = claims.getClaim(key);
            if (!claim.isPresent()) {
                return ActionResult.failure(OperationResult.NOT_CLAIMED);
            }
            final UUID defenderId = claim.get().getFactionId();
            if (defenderId.equals(attacker.get().getId())) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final Optional<War> war = activeWarBetween(attacker.get().getId(), defenderId);
            if (!war.isPresent()) {
                return ActionResult.failure(OperationResult.NOT_AT_WAR);
            }
            if (siegeByClaim.containsKey(key)) {
                return ActionResult.failure(OperationResult.ALREADY_CLAIMED);
            }
            if (shields.hasShield(defenderId)) {
                return ActionResult.failure(OperationResult.SHIELDED);
            }
            final Optional<FactionMember> member = factions.getMember(player.getId());
            final FactionRole required = settings.getPermissions().requiredFor("siege", FactionRole.OFFICER);
            if (!member.isPresent() || !member.get().getRole().atLeast(required)) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final Instant now = Instant.now();
            final Siege siege = Siege.builder()
                    .warId(war.get().getId())
                    .attackerId(attacker.get().getId())
                    .defenderId(defenderId)
                    .claim(key)
                    .state(SiegeState.ACTIVE)
                    .startedAt(now)
                    .endsAt(now.plusSeconds(settings.getWars().getSiegeDurationMinutes() * 60L))
                    .build();
            try {
                storage.sieges().save(siege).join();
                sieges.put(siege.getId(), siege);
                siegeByClaim.put(key, siege.getId());
                return ActionResult.success(siege);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not start siege", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> endSiege(final UUID siegeId) {
        return CompletableFuture.runAsync(() -> {
            // Real work happens in finishSiege; this method is kept for API symmetry.
            final Siege siege = sieges.get(siegeId);
            if (siege != null) {
                finishSiege(siege, siege.getProgress() >= 100.0);
            }
        }, executor).thenApply(ignored -> ActionResult.<Void>success());
    }

    @Override
    public Optional<Siege> getSiegeAt(final ChunkKey key) {
        final UUID id = siegeByClaim.get(key);
        return id == null ? Optional.empty() : Optional.ofNullable(sieges.get(id));
    }

    @Override
    public void addScore(final UUID warId, final UUID factionId, final int amount) {
        final War war = wars.get(warId);
        if (war == null) {
            return;
        }
        final War updated;
        if (factionId.equals(war.getAttackerId())) {
            updated = war.toBuilder().attackerScore(war.getAttackerScore() + amount).build();
        } else if (factionId.equals(war.getDefenderId())) {
            updated = war.toBuilder().defenderScore(war.getDefenderScore() + amount).build();
        } else {
            return;
        }
        wars.put(warId, updated);
        CompletableFuture.runAsync(() -> {
            try {
                storage.wars().save(updated).join();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not save war score", exception.getCause());
            }
        }, executor);
    }

    /** Called by the bootstrap scheduler every few seconds. */
    public void tick() {
        final Instant now = Instant.now();
        for (final War war : new ArrayList<>(wars.values())) {
            if ((war.getState() == WarState.ACTIVE || war.getState() == WarState.DECLARED)
                    && war.getEndsAt() != null && !war.getEndsAt().isAfter(now)) {
                final UUID winner = war.getAttackerScore() == war.getDefenderScore() ? null
                        : war.getAttackerScore() > war.getDefenderScore()
                        ? war.getAttackerId() : war.getDefenderId();
                end(war.getId(), winner);
            }
        }
        for (final Siege siege : new ArrayList<>(sieges.values())) {
            if (siege.getState() != SiegeState.ACTIVE) {
                continue;
            }
            final double progress = siege.getProgress()
                    + settings.getWars().getSiegeProgressPerSecond() * 5.0;
            final Siege updated = siege.toBuilder().progress(Math.min(100.0, progress)).build();
            sieges.put(siege.getId(), updated);
            CompletableFuture.runAsync(() -> {
                try {
                    storage.sieges().save(updated).join();
                } catch (CompletionException exception) {
                    logger.log(Level.FINE, "Could not save siege progress", exception);
                }
            }, executor);
            if (progress >= 100.0 || (siege.getEndsAt() != null && !siege.getEndsAt().isAfter(now))) {
                finishSiege(updated, progress >= 100.0);
            }
        }
    }

    private void finishSiege(final Siege siege, final boolean captured) {
        final Siege finished = siege.toBuilder()
                .state(captured ? SiegeState.CAPTURED : SiegeState.DEFENDED)
                .build();
        try {
            storage.sieges().save(finished).join();
            sieges.put(finished.getId(), finished);
            siegeByClaim.remove(finished.getClaim());
            if (captured) {
                final Optional<Claim> claim = claims.getClaim(finished.getClaim());
                if (claim.isPresent()) {
                    storage.claims().update(claim.get().toBuilder()
                            .factionId(finished.getAttackerId()).build()).join();
                    claims.reloadClaims();
                }
            }
        } catch (CompletionException exception) {
            logger.log(Level.WARNING, "Could not finish siege", exception.getCause());
        }
    }

    private Optional<War> activeWarBetween(final UUID first, final UUID second) {
        for (final War war : wars.values()) {
            if ((war.getState() == WarState.ACTIVE || war.getState() == WarState.DECLARED)
                    && ((war.getAttackerId().equals(first) && war.getDefenderId().equals(second))
                    || (war.getAttackerId().equals(second) && war.getDefenderId().equals(first)))) {
                return Optional.of(war);
            }
        }
        return Optional.empty();
    }
}

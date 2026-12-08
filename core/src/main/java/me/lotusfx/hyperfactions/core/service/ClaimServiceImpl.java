package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.event.ClaimChangeEvent;
import me.lotusfx.hyperfactions.api.event.EventBus;
import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.ChunkKey;
import me.lotusfx.hyperfactions.api.model.Claim;
import me.lotusfx.hyperfactions.api.model.ClaimAction;
import me.lotusfx.hyperfactions.api.model.ClaimFlag;
import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRelation;
import me.lotusfx.hyperfactions.api.model.FactionRole;
import me.lotusfx.hyperfactions.api.model.FlagState;
import me.lotusfx.hyperfactions.api.model.Location;
import me.lotusfx.hyperfactions.api.model.Money;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.ActionResult;
import me.lotusfx.hyperfactions.api.service.ClaimService;
import me.lotusfx.hyperfactions.api.service.EconomyService;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.api.service.OperationResult;
import me.lotusfx.hyperfactions.api.service.PowerService;
import me.lotusfx.hyperfactions.api.service.UpgradeService;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.core.config.Settings;
import me.lotusfx.hyperfactions.core.text.MessageService;
import me.lotusfx.hyperfactions.core.util.Placeholders;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * In-memory claim index with a persistent write-through repository. Protection checks
 * never touch the database.
 */
public final class ClaimServiceImpl implements ClaimService {
    private final Platform platform;
    private final Storage storage;
    private final FactionService factions;
    private final PowerService power;
    private final UpgradeService upgrades;
    private final EconomyService economy;
    private final MessageService messages;
    private final EventBus events;
    private final Executor executor;
    private final Logger logger;
    private volatile Settings settings;

    private final Map<ChunkKey, Claim> claims = new ConcurrentHashMap<>();
    private final Map<UUID, Set<ChunkKey>> byFaction = new ConcurrentHashMap<>();

    public ClaimServiceImpl(final Platform platform, final Storage storage,
                            final FactionService factions, final PowerService power,
                            final UpgradeService upgrades, final EconomyService economy,
                            final MessageService messages, final EventBus events,
                            final Settings settings, final Executor executor, final Logger logger) {
        this.platform = platform;
        this.storage = storage;
        this.factions = factions;
        this.power = power;
        this.upgrades = upgrades;
        this.economy = economy;
        this.messages = messages;
        this.events = events;
        this.settings = settings;
        this.executor = executor;
        this.logger = logger;
    }

    public void reload(final Settings settings) {
        this.settings = settings;
    }

    public void load(final Storage storage) {
        claims.clear();
        byFaction.clear();
        for (final Claim claim : storage.claims().findAll().join()) {
            index(claim);
        }
    }

    @Override
    public Optional<Claim> getClaim(final ChunkKey key) {
        return Optional.ofNullable(key == null ? null : claims.get(key));
    }

    @Override
    public Optional<Faction> getFactionAt(final ChunkKey key) {
        final Claim claim = claims.get(key);
        return claim == null ? Optional.empty() : factions.getById(claim.getFactionId());
    }

    @Override
    public boolean isWilderness(final ChunkKey key) {
        return !claims.containsKey(key);
    }

    @Override
    public Collection<Claim> getClaims(final UUID factionId) {
        final Set<ChunkKey> keys = byFaction.get(factionId);
        if (keys == null) {
            return Collections.emptyList();
        }
        final List<Claim> result = new ArrayList<>(keys.size());
        for (final ChunkKey key : keys) {
            final Claim claim = claims.get(key);
            if (claim != null) {
                result.add(claim);
            }
        }
        return result;
    }

    @Override
    public int getClaimCount(final UUID factionId) {
        final Set<ChunkKey> keys = byFaction.get(factionId);
        return keys == null ? 0 : keys.size();
    }

    @Override
    public boolean can(final PlatformPlayer player, final ChunkKey key, final ClaimAction action) {
        if (player == null || key == null) {
            return false;
        }
        final Claim claim = claims.get(key);
        if (claim == null) {
            return true;
        }
        final Optional<FactionMember> member = factions.getMember(player.getId());
        final boolean own = member.isPresent() && member.get().getFactionId().equals(claim.getFactionId());
        final ClaimFlag flag = flagFor(action);
        final boolean fallback = defaultFor(flag);
        if (own) {
            if (action == ClaimAction.PVP) {
                return claim.flag(ClaimFlag.PVP, fallback);
            }
            return true;
        }
        final FlagState explicit = claim.getFlag(flag);
        if (explicit == FlagState.DENY) {
            return false;
        }
        if (explicit == FlagState.ALLOW) {
            return true;
        }
        final FactionRelation relation = member.isPresent()
                ? factions.getRelation(member.get().getFactionId(), claim.getFactionId())
                : FactionRelation.NEUTRAL;
        switch (action) {
            case BUILD:
            case BREAK:
                return relationBuild(relation);
            case CONTAINER:
            case INTERACT:
                return relationInteract(relation);
            case ENTRY:
                return claim.flag(ClaimFlag.ENTRY, true);
            case PVP:
                return claim.flag(ClaimFlag.PVP, fallback);
            case TELEPORT:
                return claim.flag(ClaimFlag.TELEPORT, fallback);
            default:
                return claim.flag(flag, fallback);
        }
    }

    @Override
    public boolean can(final PlatformPlayer player, final Location location, final ClaimAction action) {
        return location == null || can(player, location.toChunkKey(), action);
    }

    @Override
    public CompletableFuture<ActionResult<Claim>> claim(final PlatformPlayer player, final ChunkKey key) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<Faction> faction = factions.getByPlayer(player.getId());
            if (!faction.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            if (!hasAction(faction.get().getId(), player.getId(), "claim")) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final Claim existing = claims.get(key);
            if (existing != null) {
                return ActionResult.failure(OperationResult.ALREADY_CLAIMED);
            }
            final int current = getClaimCount(faction.get().getId());
            final int max = maxClaims(faction.get().getId());
            if (current >= max) {
                return ActionResult.failure(OperationResult.LIMIT_REACHED);
            }
            if (settings.getClaims().isRequirePower()
                    && power.getPower(faction.get().getId()) <= current) {
                return ActionResult.failure(OperationResult.INSUFFICIENT_POWER);
            }
            final Money cost = Money.of(settings.getClaims().getClaimCost(),
                    settings.getEconomy().getCurrency());
            if (cost.isPositive()) {
                final ActionResult<?> payment = economy.withdraw(AccountType.FACTION,
                        faction.get().getId().toString(), cost, "claim", player.getId()).join();
                if (!payment.isSuccess()) {
                    return ActionResult.failure(payment.getResult());
                }
            }
            final Claim claim = Claim.builder()
                    .key(key)
                    .factionId(faction.get().getId())
                    .claimedBy(player.getId())
                    .build();
            try {
                if (!storage.claims().claim(claim).join()) {
                    if (cost.isPositive()) {
                        economy.deposit(AccountType.FACTION, faction.get().getId().toString(),
                                cost, "claim-refund", player.getId()).join();
                    }
                    return ActionResult.failure(OperationResult.ALREADY_CLAIMED);
                }
                index(claim);
                events.publish(new ClaimChangeEvent(claim, true, player.getId()));
                return ActionResult.success(claim);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not claim " + key, exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> unclaim(final PlatformPlayer player, final ChunkKey key) {
        return CompletableFuture.supplyAsync(() -> {
            final Claim claim = claims.get(key);
            if (claim == null) {
                return ActionResult.failure(OperationResult.NOT_CLAIMED);
            }
            if (!hasAction(claim.getFactionId(), player.getId(), "unclaim")) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            try {
                storage.claims().unclaim(key).join();
                remove(key);
                events.publish(new ClaimChangeEvent(claim, false, player.getId()));
                refund(claim.getFactionId(), player.getId());
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not unclaim " + key, exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Integer>> unclaimAll(final PlatformPlayer player) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<Faction> faction = factions.getByPlayer(player.getId());
            if (!faction.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            if (!hasAction(faction.get().getId(), player.getId(), "unclaim")) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            try {
                final Integer count = storage.claims().unclaimAll(faction.get().getId()).join();
                final Set<ChunkKey> keys = byFaction.remove(faction.get().getId());
                if (keys != null) {
                    for (final ChunkKey key : keys) {
                        claims.remove(key);
                    }
                }
                return ActionResult.success(count);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not unclaim all", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> setFlag(final PlatformPlayer player, final ChunkKey key,
                                                          final ClaimFlag flag, final FlagState state) {
        return CompletableFuture.supplyAsync(() -> {
            final Claim claim = claims.get(key);
            if (claim == null) {
                return ActionResult.failure(OperationResult.NOT_CLAIMED);
            }
            if (!hasAction(claim.getFactionId(), player.getId(), "claim")) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final Claim updated = claim.toBuilder().flag(flag, state).build();
            try {
                if (!storage.claims().update(updated).join()) {
                    return ActionResult.failure(OperationResult.ERROR);
                }
                index(updated);
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not set claim flag", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public void sendMap(final PlatformPlayer player) {
        final Location location = player.getLocation();
        if (location == null) {
            return;
        }
        final ChunkKey center = location.toChunkKey();
        final int width = settings.getClaims().getMapWidth();
        final int height = settings.getClaims().getMapHeight();
        final int halfWidth = width / 2;
        final int halfHeight = height / 2;
        final Optional<FactionMember> member = factions.getMember(player.getId());
        messages.send(player, "map.header", Placeholders.of(
                "world", center.getWorld(),
                "x", String.valueOf(center.getBlockX()),
                "z", String.valueOf(center.getBlockZ())).build());
        final StringBuilder header = new StringBuilder();
        final int pad = Math.max(0, halfWidth - 1);
        for (int i = 0; i < pad; i++) {
            header.append(' ');
        }
        header.append("N");
        player.sendMessage("\u00a77" + header);
        for (int dz = -halfHeight; dz <= halfHeight; dz++) {
            final StringBuilder row = new StringBuilder();
            if (dz == -halfHeight) {
                row.append("\u00a77W ");
            } else if (dz == halfHeight) {
                row.append("\u00a77  ");
            } else {
                row.append("\u00a77  ");
            }
            for (int dx = -halfWidth; dx <= halfWidth; dx++) {
                final ChunkKey key = center.relative(dx, dz);
                final Claim claim = claims.get(key);
                if (claim == null) {
                    row.append("\u00a78.");
                    continue;
                }
                if (dx == 0 && dz == 0) {
                    row.append("\u00a7f@");
                    continue;
                }
                final String color;
                if (member.isPresent() && member.get().getFactionId().equals(claim.getFactionId())) {
                    color = "\u00a7a";
                } else {
                    final FactionRelation relation = member.isPresent()
                            ? factions.getRelation(member.get().getFactionId(), claim.getFactionId())
                            : FactionRelation.NEUTRAL;
                    switch (relation) {
                        case ALLY: color = "\u00a7b"; break;
                        case TRUCE: color = "\u00a7e"; break;
                        case ENEMY: color = "\u00a7c"; break;
                        default: color = "\u00a77"; break;
                    }
                }
                row.append(color).append('#');
            }
            if (dz == 0) {
                row.append(" \u00a77E");
            }
            player.sendMessage(row.toString());
        }
        player.sendMessage("\u00a77Legend: \u00a7a#\u00a77 yours, \u00a7b#\u00a77 ally, \u00a7e#\u00a77 truce, \u00a7c#\u00a77 enemy, \u00a77#\u00a77 other");
    }

    @Override
    public CompletableFuture<Void> reloadClaims() {
        return CompletableFuture.runAsync(() -> {
            try {
                load(storage);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not reload claims", exception.getCause());
            }
        }, executor);
    }

    private void index(final Claim claim) {
        claims.put(claim.getKey(), claim);
        byFaction.computeIfAbsent(claim.getFactionId(), key -> ConcurrentHashMap.newKeySet())
                .add(claim.getKey());
    }

    private void remove(final ChunkKey key) {
        final Claim removed = claims.remove(key);
        if (removed != null) {
            final Set<ChunkKey> keys = byFaction.get(removed.getFactionId());
            if (keys != null) {
                keys.remove(key);
            }
        }
    }

    private int maxClaims(final UUID factionId) {
        final int base = settings.getClaims().getMaxClaims();
        final double bonus = upgrades.getEffect(factionId, "max-claims");
        return base + (int) Math.floor(bonus);
    }

    private void refund(final UUID factionId, final UUID actorId) {
        if (settings.getClaims().getUnclaimRefund().signum() <= 0) {
            return;
        }
        economy.deposit(AccountType.FACTION, factionId.toString(),
                Money.of(settings.getClaims().getUnclaimRefund(), settings.getEconomy().getCurrency()),
                "unclaim-refund", actorId);
    }

    private boolean hasAction(final UUID factionId, final UUID playerId, final String action) {
        final Optional<FactionMember> member = factions.getMember(playerId);
        if (!member.isPresent() || !member.get().getFactionId().equals(factionId)) {
            return false;
        }
        final FactionRole required = settings.getPermissions().requiredFor(action, FactionRole.MEMBER);
        return member.get().getRole().atLeast(required);
    }

    private boolean relationBuild(final FactionRelation relation) {
        switch (relation) {
            case ALLY: return settings.getClaims().isAllyBuild();
            case TRUCE: return settings.getClaims().isTruceBuild();
            case ENEMY: return settings.getClaims().isEnemyBuild();
            default: return settings.getClaims().isNeutralBuild();
        }
    }

    private boolean relationInteract(final FactionRelation relation) {
        switch (relation) {
            case ALLY: return settings.getClaims().isAllyInteract();
            case TRUCE: return settings.getClaims().isTruceInteract();
            case ENEMY: return settings.getClaims().isEnemyInteract();
            default: return settings.getClaims().isNeutralInteract();
        }
    }

    private ClaimFlag flagFor(final ClaimAction action) {
        switch (action) {
            case BUILD: return ClaimFlag.BUILD;
            case BREAK: return ClaimFlag.BREAK;
            case CONTAINER: return ClaimFlag.CONTAINERS;
            case INTERACT: return ClaimFlag.INTERACT;
            case PVP: return ClaimFlag.PVP;
            case EXPLOSION: return ClaimFlag.EXPLOSIONS;
            case FIRE_SPREAD: return ClaimFlag.FIRE_SPREAD;
            case MOB_GRIEFING: return ClaimFlag.MOB_GRIEFING;
            case ENTRY: return ClaimFlag.ENTRY;
            case TELEPORT: return ClaimFlag.TELEPORT;
            case ANIMAL_SPAWN: return ClaimFlag.ANIMAL_SPAWNING;
            case MONSTER_SPAWN: return ClaimFlag.MONSTER_SPAWNING;
            default: return ClaimFlag.INTERACT;
        }
    }

    private boolean defaultFor(final ClaimFlag flag) {
        final Boolean value = settings.getClaims().getDefaultFlags().get(flag);
        return value == null || value;
    }
}

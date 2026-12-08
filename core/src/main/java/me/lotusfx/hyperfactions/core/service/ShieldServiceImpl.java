package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRole;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.ActionResult;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.api.service.OperationResult;
import me.lotusfx.hyperfactions.api.service.ShieldService;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.core.config.Settings;
import me.lotusfx.hyperfactions.core.state.FactionCache;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Faction shields stored on the faction row. A shield blocks overclaims and siege
 * capture until it expires or is broken by a war.
 */
public final class ShieldServiceImpl implements ShieldService {
    private final FactionService factions;
    private final FactionCache cache;
    private final Storage storage;
    private final Executor executor;
    private final Logger logger;
    private volatile Settings settings;

    public ShieldServiceImpl(final FactionService factions, final FactionCache cache,
                             final Storage storage, final Settings settings,
                             final Executor executor, final Logger logger) {
        this.factions = factions;
        this.cache = cache;
        this.storage = storage;
        this.executor = executor;
        this.logger = logger;
        this.settings = settings;
    }

    public void reload(final Settings settings) {
        this.settings = settings;
    }

    @Override
    public boolean hasShield(final UUID factionId) {
        return cache.faction(factionId)
                .map(faction -> faction.isShieldActive(Instant.now()))
                .orElse(false);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> activate(final PlatformPlayer player,
                                                          final UUID factionId,
                                                          final long seconds) {
        return CompletableFuture.supplyAsync(() -> {
            if (!settings.getShields().isEnabled()) {
                return ActionResult.failure(OperationResult.DISABLED);
            }
            final Optional<FactionMember> member = factions.getMember(player.getId());
            if (!member.isPresent() || !member.get().getFactionId().equals(factionId)) {
                return ActionResult.failure(OperationResult.NOT_IN_FACTION);
            }
            final FactionRole required = settings.getPermissions()
                    .requiredFor("upgrade", FactionRole.OFFICER);
            if (!member.get().getRole().atLeast(required)) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final Optional<Faction> found = cache.faction(factionId);
            if (!found.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            final long capped = Math.max(1L, Math.min(seconds,
                    settings.getShields().getMaxHours() * 3600L));
            final Instant until = Instant.now().plusSeconds(capped);
            try {
                final Faction saved = storage.factions().save(
                        found.get().toBuilder().shieldUntil(until).build()).join();
                cache.index(saved);
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not activate shield", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> breakShield(final UUID factionId, final String reason) {
        return CompletableFuture.runAsync(() -> {
            final Optional<Faction> found = cache.faction(factionId);
            if (!found.isPresent() || !found.get().isShieldActive(Instant.now())) {
                return;
            }
            try {
                final Faction saved = storage.factions().save(
                        found.get().toBuilder().shieldUntil(null).build()).join();
                cache.index(saved);
                logger.info("Shield of " + found.get().getName() + " broken: " + reason);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not break shield", exception.getCause());
            }
        }, executor);
    }
}

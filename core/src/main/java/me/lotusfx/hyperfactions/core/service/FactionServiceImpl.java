package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.event.FactionCreateEvent;
import me.lotusfx.hyperfactions.api.event.FactionDisbandEvent;
import me.lotusfx.hyperfactions.api.event.RelationChangeEvent;
import me.lotusfx.hyperfactions.api.event.EventBus;
import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionBan;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRelation;
import me.lotusfx.hyperfactions.api.model.FactionRole;
import me.lotusfx.hyperfactions.api.model.Invite;
import me.lotusfx.hyperfactions.api.model.Location;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.ActionResult;
import me.lotusfx.hyperfactions.api.service.AuditService;
import me.lotusfx.hyperfactions.api.service.EconomyService;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.api.service.OperationResult;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.core.config.Settings;
import me.lotusfx.hyperfactions.core.state.FactionCache;
import me.lotusfx.hyperfactions.core.text.MessageService;
import me.lotusfx.hyperfactions.core.util.Names;
import me.lotusfx.hyperfactions.core.util.Placeholders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Default faction service. Reads are lock-free cache reads; every mutation persists
 * before it updates the cache so a restart can never resurrect a mutation that failed.
 */
public final class FactionServiceImpl implements FactionService {
    private final Platform platform;
    private final Storage storage;
    private final FactionCache cache;
    private final MessageService messages;
    private final EventBus events;
    private final AuditService audit;
    private final EconomyService economy;
    private final Executor executor;
    private final Logger logger;
    private volatile Settings settings;

    public FactionServiceImpl(final Platform platform, final Storage storage,
                              final FactionCache cache, final Settings settings,
                              final MessageService messages, final EventBus events,
                              final AuditService audit, final EconomyService economy,
                              final Executor executor, final Logger logger) {
        this.platform = platform;
        this.storage = storage;
        this.cache = cache;
        this.settings = settings;
        this.messages = messages;
        this.events = events;
        this.audit = audit;
        this.economy = economy;
        this.executor = executor;
        this.logger = logger;
    }

    public void reload(final Settings settings) {
        this.settings = settings;
    }

    public FactionCache getCache() {
        return cache;
    }

    @Override
    public CompletableFuture<ActionResult<Faction>> create(final UUID leaderId, final String name) {
        return CompletableFuture.supplyAsync(() -> {
            if (leaderId == null) {
                return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
            }
            if (cache.member(leaderId).isPresent()) {
                return ActionResult.failure(OperationResult.ALREADY_IN_FACTION);
            }
            final String trimmed = name == null ? "" : name.trim();
            final Settings.Factions config = settings.getFactions();
            if (!Names.isValidFactionName(trimmed, config.getNameMin(), config.getNameMax())) {
                return ActionResult.failure(OperationResult.INVALID_NAME);
            }
            if (cache.factionByName(trimmed).isPresent()) {
                return ActionResult.failure(OperationResult.NAME_TAKEN);
            }
            try {
                final MoneyAmount cost = new MoneyAmount(config.getCreateCost());
                if (cost.positive()) {
                    final ActionResult<?> payment = economy.withdraw(
                            me.lotusfx.hyperfactions.api.model.AccountType.PLAYER, leaderId.toString(),
                            economy.zero().add(me.lotusfx.hyperfactions.api.model.Money.of(
                                    config.getCreateCost(), settings.getEconomy().getCurrency())),
                            "faction-create", leaderId).join();
                    if (!payment.isSuccess()) {
                        return ActionResult.failure(payment.getResult());
                    }
                }
                Faction faction = Faction.builder()
                        .name(trimmed)
                        .leaderId(leaderId)
                        .open(config.isOpenByDefault())
                        .build();
                faction = storage.factions().save(faction).join();
                final FactionMember leader = FactionMember.builder()
                        .factionId(faction.getId())
                        .playerId(leaderId)
                        .lastKnownName(nameOf(leaderId))
                        .role(FactionRole.LEADER)
                        .power(settings.getPower().getStartingPower())
                        .build();
                storage.members().save(leader).join();
                cache.index(faction);
                cache.index(leader);
                events.publish(new FactionCreateEvent(faction));
                audit.log(leaderId, "faction.create", faction.getName(), "created faction")
                        .exceptionally(error -> null);
                return ActionResult.success(faction);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not create faction " + trimmed, exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> disband(final UUID factionId, final UUID actorId) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<Faction> found = cache.faction(factionId);
            if (!found.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            final Faction faction = found.get();
            if (!faction.getLeaderId().equals(actorId)) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            try {
                storage.claims().unclaimAll(factionId).join();
                storage.members().deleteByFaction(factionId).join();
                storage.relations().deleteByFaction(factionId).join();
                storage.invites().deleteByFaction(factionId).join();
                storage.warps().deleteByFaction(factionId).join();
                storage.homes().deleteByFaction(factionId).join();
                storage.bans().deleteByFaction(factionId).join();
                storage.upgrades().deleteByFaction(factionId).join();
                storage.chests().delete(factionId).join();
                storage.questProgress().deleteByOwner(factionId).join();
                storage.factions().delete(factionId).join();
                cache.removeFaction(factionId);
                events.publish(new FactionDisbandEvent(factionId, faction.getName(), actorId));
                audit.log(actorId, "faction.disband", faction.getName(), "disbanded faction")
                        .exceptionally(error -> null);
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not disband faction " + faction.getName(),
                        exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Faction>> rename(final UUID factionId, final UUID actorId,
                                                           final String name) {
        return updateFaction(factionId, actorId, "disband", faction -> {
            final String trimmed = name == null ? "" : name.trim();
            if (!Names.isValidFactionName(trimmed, settings.getFactions().getNameMin(),
                    settings.getFactions().getNameMax())) {
                return null;
            }
            if (cache.factionByName(trimmed).isPresent()
                    && !cache.factionByName(trimmed).get().getId().equals(factionId)) {
                return null;
            }
            return faction.toBuilder().name(trimmed).build();
        }, "faction.rename");
    }

    @Override
    public CompletableFuture<ActionResult<Faction>> setTag(final UUID factionId, final UUID actorId,
                                                           final String tag) {
        return updateFaction(factionId, actorId, "invite", faction -> {
            final String trimmed = tag == null ? "" : tag.trim();
            if (!trimmed.isEmpty() && !Names.isValidTag(trimmed, settings.getFactions().getTagMin(),
                    settings.getFactions().getTagMax())) {
                return null;
            }
            return faction.toBuilder().tag(trimmed).build();
        }, "faction.tag");
    }

    @Override
    public CompletableFuture<ActionResult<Faction>> setDescription(final UUID factionId,
                                                                   final UUID actorId,
                                                                   final String description) {
        return updateFaction(factionId, actorId, "invite", faction -> {
            final String value = description == null ? "" : description.trim();
            if (value.length() > settings.getFactions().getDescriptionMax()) {
                return null;
            }
            return faction.toBuilder().description(value).build();
        }, "faction.description");
    }

    @Override
    public CompletableFuture<ActionResult<Faction>> setColor(final UUID factionId, final UUID actorId,
                                                             final String color) {
        return updateFaction(factionId, actorId, "invite", faction -> {
            if (!settings.getFactions().isAllowColors()) {
                return null;
            }
            final String value = color == null ? "" : color.trim();
            if (!value.isEmpty() && !value.matches("^[A-Za-z_]{2,24}$")) {
                return null;
            }
            return faction.toBuilder().color(value).build();
        }, "faction.color");
    }

    @Override
    public CompletableFuture<ActionResult<Faction>> setMotd(final UUID factionId, final UUID actorId,
                                                            final String motd) {
        return updateFaction(factionId, actorId, "invite", faction -> {
            final String value = motd == null ? "" : motd.trim();
            if (value.length() > settings.getFactions().getMotdMax()) {
                return null;
            }
            return faction.toBuilder().motd(value).build();
        }, "faction.motd");
    }

    @Override
    public CompletableFuture<ActionResult<Faction>> setOpen(final UUID factionId, final UUID actorId,
                                                            final boolean open) {
        return updateFaction(factionId, actorId, "invite",
                faction -> faction.toBuilder().open(open).build(), "faction.open");
    }

    @Override
    public CompletableFuture<ActionResult<Faction>> setTaxRate(final UUID factionId, final UUID actorId,
                                                               final BigDecimal rate) {
        return updateFaction(factionId, actorId, "tax", faction -> {
            final BigDecimal value = rate == null ? BigDecimal.ZERO : rate;
            if (value.signum() < 0 || value.compareTo(settings.getFactions().getMaxTaxRate()) > 0) {
                return null;
            }
            return faction.toBuilder().taxRate(value).build();
        }, "faction.tax");
    }

    @Override
    public CompletableFuture<ActionResult<Faction>> setHome(final UUID factionId, final UUID actorId,
                                                            final Location location) {
        return updateFaction(factionId, actorId, "sethome", faction -> {
            if (location == null) {
                return null;
            }
            return faction.toBuilder().home(location).build();
        }, "faction.home");
    }

    @Override
    public CompletableFuture<ActionResult<Void>> invite(final UUID factionId, final UUID actorId,
                                                        final UUID targetId) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<Faction> found = cache.faction(factionId);
            if (!found.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            final OperationResult permission = requireRole(factionId, actorId, "invite");
            if (!permission.isSuccess()) {
                return ActionResult.failure(permission);
            }
            if (cache.member(targetId).isPresent()) {
                return ActionResult.failure(OperationResult.ALREADY_IN_FACTION);
            }
            final Optional<FactionBan> ban = activeBan(factionId, targetId);
            if (ban.isPresent()) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            try {
                final Instant now = Instant.now();
                final Invite invite = new Invite(factionId, targetId, actorId, now,
                        now.plusSeconds(settings.getFactions().getInviteExpirySeconds()));
                storage.invites().save(invite).join();
                cache.addInvite(invite);
                platform.getPlayer(targetId).ifPresent(player -> messages.send(player, "faction.invite-received",
                        Placeholders.of("faction", found.get().getName(), "player", nameOf(actorId)).build()));
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not invite " + targetId, exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Faction>> join(final UUID factionId, final UUID playerId) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<Faction> found = cache.faction(factionId);
            if (!found.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            if (cache.member(playerId).isPresent()) {
                return ActionResult.failure(OperationResult.ALREADY_IN_FACTION);
            }
            final Faction faction = found.get();
            if (activeBan(factionId, playerId).isPresent()) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final boolean invited = cache.invite(factionId, playerId).isPresent();
            if (!faction.isOpen() && !invited) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            if (cache.membersOf(factionId).size() >= settings.getFactions().getMaxMembers()) {
                return ActionResult.failure(OperationResult.FULL);
            }
            try {
                final FactionMember member = FactionMember.builder()
                        .factionId(factionId)
                        .playerId(playerId)
                        .lastKnownName(nameOf(playerId))
                        .role(FactionRole.MEMBER)
                        .power(settings.getPower().getStartingPower())
                        .build();
                storage.members().save(member).join();
                storage.invites().delete(factionId, playerId).join();
                cache.index(member);
                cache.removeInvite(factionId, playerId);
                return ActionResult.success(faction);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not join faction", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> leave(final UUID playerId) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<FactionMember> found = cache.member(playerId);
            if (!found.isPresent()) {
                return ActionResult.failure(OperationResult.NOT_IN_FACTION);
            }
            final FactionMember member = found.get();
            final Optional<Faction> faction = cache.faction(member.getFactionId());
            try {
                if (member.getRole() == FactionRole.LEADER) {
                    if (cache.membersOf(member.getFactionId()).size() > 1) {
                        return ActionResult.failure(OperationResult.NO_PERMISSION);
                    }
                    if (faction.isPresent()) {
                        return disband(member.getFactionId(), playerId).join().isSuccess()
                                ? ActionResult.<Void>success()
                                : ActionResult.<Void>failure(OperationResult.ERROR);
                    }
                }
                storage.members().delete(member.getFactionId(), playerId).join();
                cache.removeMember(playerId);
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not leave faction", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> kick(final UUID actorId, final UUID targetId) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<FactionMember> actor = cache.member(actorId);
            final Optional<FactionMember> target = cache.member(targetId);
            if (!actor.isPresent() || !target.isPresent()
                    || !actor.get().getFactionId().equals(target.get().getFactionId())) {
                return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
            }
            final FactionMember actorMember = actor.get();
            final FactionMember targetMember = target.get();
            if (actorMember.getRole().isAtMost(targetMember.getRole())
                    || !actorMember.getRole().atLeast(FactionRole.OFFICER)) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            try {
                storage.members().delete(targetMember.getFactionId(), targetId).join();
                cache.removeMember(targetId);
                audit.log(actorId, "faction.kick", nameOf(targetId), "kicked member")
                        .exceptionally(error -> null);
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not kick " + targetId, exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> promote(final UUID actorId, final UUID targetId) {
        return changeRole(actorId, targetId, true);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> demote(final UUID actorId, final UUID targetId) {
        return changeRole(actorId, targetId, false);
    }

    private CompletableFuture<ActionResult<Void>> changeRole(final UUID actorId, final UUID targetId,
                                                             final boolean promote) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<FactionMember> actor = cache.member(actorId);
            final Optional<FactionMember> target = cache.member(targetId);
            if (!actor.isPresent() || !target.isPresent()
                    || !actor.get().getFactionId().equals(target.get().getFactionId())) {
                return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
            }
            if (actor.get().getRole() != FactionRole.LEADER || target.get().getRole() == FactionRole.LEADER) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final FactionRole current = target.get().getRole();
            final FactionRole next;
            if (promote) {
                next = current == FactionRole.RECRUIT ? FactionRole.MEMBER
                        : current == FactionRole.MEMBER ? FactionRole.OFFICER : FactionRole.OFFICER;
            } else {
                next = current == FactionRole.OFFICER ? FactionRole.MEMBER
                        : current == FactionRole.MEMBER ? FactionRole.RECRUIT : FactionRole.RECRUIT;
            }
            if (next == current) {
                return ActionResult.failure(OperationResult.LIMIT_REACHED);
            }
            try {
                final FactionMember updated = target.get().toBuilder().role(next).build();
                storage.members().save(updated).join();
                cache.index(updated);
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not change role", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> transferLeadership(final UUID factionId,
                                                                    final UUID actorId,
                                                                    final UUID targetId) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<Faction> faction = cache.faction(factionId);
            final Optional<FactionMember> actor = cache.member(actorId);
            final Optional<FactionMember> target = cache.member(targetId);
            if (!faction.isPresent() || !actor.isPresent() || !target.isPresent()) {
                return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
            }
            if (!faction.get().getLeaderId().equals(actorId)
                    || !target.get().getFactionId().equals(factionId)) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            try {
                storage.members().save(actor.get().toBuilder().role(FactionRole.OFFICER).build()).join();
                storage.members().save(target.get().toBuilder().role(FactionRole.LEADER).build()).join();
                final Faction updated = storage.factions().save(
                        faction.get().toBuilder().leaderId(targetId).build()).join();
                cache.index(updated);
                cache.index(actor.get().toBuilder().role(FactionRole.OFFICER).build());
                cache.index(target.get().toBuilder().role(FactionRole.LEADER).build());
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not transfer leadership", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> ban(final UUID factionId, final UUID actorId,
                                                     final UUID targetId, final String reason) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<Faction> faction = cache.faction(factionId);
            if (!faction.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            final OperationResult permission = requireRole(factionId, actorId, "ban");
            if (!permission.isSuccess()) {
                return ActionResult.failure(permission);
            }
            if (actorId.equals(targetId) || faction.get().getLeaderId().equals(targetId)) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            try {
                final FactionBan ban = new FactionBan(factionId, targetId, actorId, reason,
                        Instant.now(), null);
                storage.bans().save(ban).join();
                if (cache.member(targetId).isPresent()) {
                    storage.members().delete(factionId, targetId).join();
                    cache.removeMember(targetId);
                }
                storage.invites().delete(factionId, targetId).join();
                cache.removeInvite(factionId, targetId);
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not ban " + targetId, exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> unban(final UUID factionId, final UUID actorId,
                                                       final UUID targetId) {
        return CompletableFuture.supplyAsync(() -> {
            final OperationResult permission = requireRole(factionId, actorId, "unban");
            if (!permission.isSuccess()) {
                return ActionResult.failure(permission);
            }
            try {
                storage.bans().delete(factionId, targetId).join();
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not unban " + targetId, exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> setRelation(final UUID actorFactionId,
                                                             final UUID actorId,
                                                             final UUID targetFactionId,
                                                             final FactionRelation relation) {
        return CompletableFuture.supplyAsync(() -> {
            if (actorFactionId.equals(targetFactionId)) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            if (!cache.faction(targetFactionId).isPresent()) {
                return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
            }
            final OperationResult permission = requireRole(actorFactionId, actorId, "relation");
            if (!permission.isSuccess()) {
                return ActionResult.failure(permission);
            }
            try {
                storage.relations().set(actorFactionId, targetFactionId, relation).join();
                cache.setRelation(actorFactionId, targetFactionId, relation);
                events.publish(new RelationChangeEvent(actorFactionId, targetFactionId, relation));
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not set relation", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public FactionRelation getRelation(final UUID firstFactionId, final UUID secondFactionId) {
        return cache.relation(firstFactionId, secondFactionId);
    }

    @Override
    public Optional<Faction> getById(final UUID factionId) {
        return cache.faction(factionId);
    }

    @Override
    public Optional<Faction> getByName(final String name) {
        return cache.factionByName(name);
    }

    @Override
    public Optional<Faction> getByPlayer(final UUID playerId) {
        return cache.member(playerId).flatMap(member -> cache.faction(member.getFactionId()));
    }

    @Override
    public Collection<Faction> getAll() {
        return cache.factions();
    }

    @Override
    public List<FactionMember> getMembers(final UUID factionId) {
        return cache.membersOf(factionId);
    }

    @Override
    public List<FactionMember> getAllMembers() {
        return cache.allMembers();
    }

    @Override
    public Optional<FactionMember> getMember(final UUID playerId) {
        return cache.member(playerId);
    }

    @Override
    public FactionRole getRole(final UUID playerId) {
        return cache.member(playerId).map(FactionMember::getRole).orElse(FactionRole.RECRUIT);
    }

    @Override
    public boolean isMember(final UUID factionId, final UUID playerId) {
        return cache.member(playerId).map(member -> member.getFactionId().equals(factionId)).orElse(false);
    }

    @Override
    public int getOnlineMembers(final UUID factionId) {
        int online = 0;
        for (final FactionMember member : cache.membersOf(factionId)) {
            if (platform.getPlayer(member.getPlayerId()).map(PlatformPlayer::isOnline).orElse(false)) {
                online++;
            }
        }
        return online;
    }

    @Override
    public CompletableFuture<Void> updateMember(final FactionMember member) {
        return CompletableFuture.runAsync(() -> {
            try {
                storage.members().save(member).join();
                cache.index(member);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not update member " + member.getPlayerId(),
                        exception.getCause());
            }
        }, executor);
    }

    @Override
    public void onPlayerJoin(final PlatformPlayer player) {
        final Optional<FactionMember> found = cache.member(player.getId());
        if (!found.isPresent()) {
            return;
        }
        final FactionMember member = found.get();
        final FactionMember updated = member.toBuilder()
                .lastKnownName(player.getName())
                .lastSeen(Instant.now())
                .build();
        cache.index(updated);
        updateMember(updated);
        cache.faction(member.getFactionId()).ifPresent(faction -> {
            if (!faction.getMotd().isEmpty()) {
                messages.send(player, "faction.motd", Placeholders.of(
                        "faction", faction.getName(), "motd", faction.getMotd()).build());
            }
        });
    }

    @Override
    public void onPlayerQuit(final PlatformPlayer player) {
        cache.member(player.getId()).ifPresent(member -> {
            final FactionMember updated = member.toBuilder().lastSeen(Instant.now()).build();
            cache.index(updated);
            updateMember(updated);
        });
    }

    public Optional<FactionBan> activeBan(final UUID factionId, final UUID playerId) {
        try {
            final Optional<FactionBan> ban = storage.bans().find(factionId, playerId).join();
            if (ban.isPresent() && ban.get().isActive(Instant.now())) {
                return ban;
            }
        } catch (CompletionException exception) {
            logger.log(Level.FINE, "Could not read ban", exception);
        }
        return Optional.empty();
    }

    private CompletableFuture<ActionResult<Faction>> updateFaction(
            final UUID factionId, final UUID actorId, final String action,
            final java.util.function.Function<Faction, Faction> mutator, final String auditAction) {
        return CompletableFuture.supplyAsync(() -> {
            final Optional<Faction> found = cache.faction(factionId);
            if (!found.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            final OperationResult permission = requireRole(factionId, actorId, action);
            if (!permission.isSuccess()) {
                return ActionResult.failure(permission);
            }
            final Faction changed = mutator.apply(found.get());
            if (changed == null) {
                return ActionResult.failure(OperationResult.INVALID_NAME);
            }
            try {
                final Faction saved = storage.factions().save(changed).join();
                cache.index(saved);
                audit.log(actorId, auditAction, saved.getName(), action).exceptionally(error -> null);
                return ActionResult.success(saved);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not update faction " + factionId, exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    private OperationResult requireRole(final UUID factionId, final UUID playerId, final String action) {
        final Optional<FactionMember> member = cache.member(playerId);
        if (!member.isPresent() || !member.get().getFactionId().equals(factionId)) {
            return OperationResult.NOT_IN_FACTION;
        }
        final FactionRole required = settings.getPermissions().requiredFor(action, FactionRole.MEMBER);
        return member.get().getRole().atLeast(required)
                ? OperationResult.SUCCESS : OperationResult.NO_PERMISSION;
    }

    private String nameOf(final UUID playerId) {
        return platform.getPlayer(playerId).map(PlatformPlayer::getName)
                .orElseGet(() -> playerId.toString().substring(0, 8));
    }

    private static final class MoneyAmount {
        private final BigDecimal value;

        private MoneyAmount(final BigDecimal value) {
            this.value = value == null ? BigDecimal.ZERO : value;
        }

        private boolean positive() {
            return value.signum() > 0;
        }
    }
}

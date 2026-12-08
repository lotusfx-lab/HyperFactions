package me.lotusfx.hyperfactions.api.service;

import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRelation;
import me.lotusfx.hyperfactions.api.model.FactionRole;
import me.lotusfx.hyperfactions.api.model.Location;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Faction lifecycle, membership, roles, relations and metadata.
 *
 * <p>Read methods are synchronous and served from the in-memory cache. Mutations are
 * asynchronous because they persist before changing the cache.</p>
 */
public interface FactionService {
    CompletableFuture<ActionResult<Faction>> create(UUID leaderId, String name);

    CompletableFuture<ActionResult<Void>> disband(UUID factionId, UUID actorId);

    CompletableFuture<ActionResult<Faction>> rename(UUID factionId, UUID actorId, String name);

    CompletableFuture<ActionResult<Faction>> setTag(UUID factionId, UUID actorId, String tag);

    CompletableFuture<ActionResult<Faction>> setDescription(UUID factionId, UUID actorId, String description);

    CompletableFuture<ActionResult<Faction>> setColor(UUID factionId, UUID actorId, String color);

    CompletableFuture<ActionResult<Faction>> setMotd(UUID factionId, UUID actorId, String motd);

    CompletableFuture<ActionResult<Faction>> setOpen(UUID factionId, UUID actorId, boolean open);

    CompletableFuture<ActionResult<Faction>> setTaxRate(UUID factionId, UUID actorId, BigDecimal rate);

    CompletableFuture<ActionResult<Faction>> setHome(UUID factionId, UUID actorId, Location location);

    CompletableFuture<ActionResult<Void>> invite(UUID factionId, UUID actorId, UUID targetId);

    CompletableFuture<ActionResult<Faction>> join(UUID factionId, UUID playerId);

    CompletableFuture<ActionResult<Void>> leave(UUID playerId);

    CompletableFuture<ActionResult<Void>> kick(UUID actorId, UUID targetId);

    CompletableFuture<ActionResult<Void>> promote(UUID actorId, UUID targetId);

    CompletableFuture<ActionResult<Void>> demote(UUID actorId, UUID targetId);

    CompletableFuture<ActionResult<Void>> transferLeadership(UUID factionId, UUID actorId, UUID targetId);

    CompletableFuture<ActionResult<Void>> ban(UUID factionId, UUID actorId, UUID targetId, String reason);

    CompletableFuture<ActionResult<Void>> unban(UUID factionId, UUID actorId, UUID targetId);

    CompletableFuture<ActionResult<Void>> setRelation(UUID actorFactionId, UUID actorId,
                                                       UUID targetFactionId, FactionRelation relation);

    FactionRelation getRelation(UUID firstFactionId, UUID secondFactionId);

    Optional<Faction> getById(UUID factionId);

    Optional<Faction> getByName(String name);

    Optional<Faction> getByPlayer(UUID playerId);

    Collection<Faction> getAll();

    List<FactionMember> getMembers(UUID factionId);

    List<FactionMember> getAllMembers();

    Optional<FactionMember> getMember(UUID playerId);

    FactionRole getRole(UUID playerId);

    boolean isMember(UUID factionId, UUID playerId);

    int getOnlineMembers(UUID factionId);

    CompletableFuture<Void> updateMember(FactionMember member);

    void onPlayerJoin(PlatformPlayer player);

    void onPlayerQuit(PlatformPlayer player);
}

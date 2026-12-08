package me.lotusfx.hyperfactions.platform.bukkit.event;

import me.lotusfx.hyperfactions.api.model.Claim;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

/**
 * Bukkit custom event fired when a chunk is claimed or unclaimed.
 * Wraps {@link me.lotusfx.hyperfactions.api.event.ClaimChangeEvent}.
 */
public class ClaimChangeEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final me.lotusfx.hyperfactions.api.event.ClaimChangeEvent sourceEvent;
    private final Claim claim;
    private final boolean claimed;
    private final UUID actorId;

    public ClaimChangeEvent(me.lotusfx.hyperfactions.api.event.ClaimChangeEvent sourceEvent) {
        this.sourceEvent = sourceEvent;
        this.claim = sourceEvent == null ? null : sourceEvent.getClaim();
        this.claimed = sourceEvent != null && sourceEvent.isClaimed();
        this.actorId = sourceEvent == null ? null : sourceEvent.getActorId();
    }

    public ClaimChangeEvent(Claim claim, boolean claimed, UUID actorId) {
        this.sourceEvent = null;
        this.claim = claim;
        this.claimed = claimed;
        this.actorId = actorId;
    }

    public Claim getClaim() { return claim; }
    public boolean isClaimed() { return claimed; }
    public UUID getActorId() { return actorId; }
    public me.lotusfx.hyperfactions.api.event.ClaimChangeEvent getSourceEvent() { return sourceEvent; }

    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}

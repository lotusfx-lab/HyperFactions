package me.lotusfx.hyperfactions.platform.bukkit.event;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

/**
 * Bukkit custom event fired when a faction is disbanded.
 * Wraps {@link me.lotusfx.hyperfactions.api.event.FactionDisbandEvent}.
 */
public class FactionDisbandEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final me.lotusfx.hyperfactions.api.event.FactionDisbandEvent sourceEvent;
    private final UUID factionId;
    private final String name;
    private final UUID actorId;

    public FactionDisbandEvent(me.lotusfx.hyperfactions.api.event.FactionDisbandEvent sourceEvent) {
        this.sourceEvent = sourceEvent;
        if (sourceEvent != null) {
            this.factionId = sourceEvent.getFactionId();
            this.name = sourceEvent.getName();
            this.actorId = sourceEvent.getActorId();
        } else {
            this.factionId = null;
            this.name = "";
            this.actorId = null;
        }
    }

    public FactionDisbandEvent(UUID factionId, String name, UUID actorId) {
        this.sourceEvent = null;
        this.factionId = factionId;
        this.name = name == null ? "" : name;
        this.actorId = actorId;
    }

    public UUID getFactionId() { return factionId; }
    public String getName() { return name; }
    public UUID getActorId() { return actorId; }
    public me.lotusfx.hyperfactions.api.event.FactionDisbandEvent getSourceEvent() { return sourceEvent; }

    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}

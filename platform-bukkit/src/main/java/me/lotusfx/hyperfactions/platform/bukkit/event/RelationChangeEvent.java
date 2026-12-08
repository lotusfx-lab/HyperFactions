package me.lotusfx.hyperfactions.platform.bukkit.event;

import me.lotusfx.hyperfactions.api.model.FactionRelation;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

/**
 * Bukkit custom event fired when faction relations change.
 * Wraps {@link me.lotusfx.hyperfactions.api.event.RelationChangeEvent}.
 */
public class RelationChangeEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final me.lotusfx.hyperfactions.api.event.RelationChangeEvent sourceEvent;
    private final UUID factionId;
    private final UUID otherFactionId;
    private final FactionRelation relation;

    public RelationChangeEvent(me.lotusfx.hyperfactions.api.event.RelationChangeEvent sourceEvent) {
        this.sourceEvent = sourceEvent;
        if (sourceEvent != null) {
            this.factionId = sourceEvent.getFactionId();
            this.otherFactionId = sourceEvent.getOtherFactionId();
            this.relation = sourceEvent.getRelation();
        } else {
            this.factionId = null;
            this.otherFactionId = null;
            this.relation = null;
        }
    }

    public RelationChangeEvent(UUID factionId, UUID otherFactionId, FactionRelation relation) {
        this.sourceEvent = null;
        this.factionId = factionId;
        this.otherFactionId = otherFactionId;
        this.relation = relation;
    }

    public UUID getFactionId() { return factionId; }
    public UUID getOtherFactionId() { return otherFactionId; }
    public FactionRelation getRelation() { return relation; }
    public me.lotusfx.hyperfactions.api.event.RelationChangeEvent getSourceEvent() { return sourceEvent; }

    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}

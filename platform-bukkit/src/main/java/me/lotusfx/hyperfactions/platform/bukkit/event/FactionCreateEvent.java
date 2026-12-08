package me.lotusfx.hyperfactions.platform.bukkit.event;

import me.lotusfx.hyperfactions.api.model.Faction;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Bukkit custom event fired when a faction is created.
 * Wraps {@link me.lotusfx.hyperfactions.api.event.FactionCreateEvent}.
 */
public class FactionCreateEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final me.lotusfx.hyperfactions.api.event.FactionCreateEvent sourceEvent;
    private final Faction faction;

    public FactionCreateEvent(me.lotusfx.hyperfactions.api.event.FactionCreateEvent sourceEvent) {
        this.sourceEvent = sourceEvent;
        this.faction = sourceEvent == null ? null : sourceEvent.getFaction();
    }

    public FactionCreateEvent(Faction faction) {
        this.sourceEvent = null;
        this.faction = faction;
    }

    public Faction getFaction() {
        return faction;
    }

    public me.lotusfx.hyperfactions.api.event.FactionCreateEvent getSourceEvent() {
        return sourceEvent;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}

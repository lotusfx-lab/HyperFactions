package me.lotusfx.hyperfactions.api.event;

import me.lotusfx.hyperfactions.api.model.Faction;

import java.time.Instant;
import java.util.Objects;

/**
 * Published after a faction is created and persisted.
 */
public final class FactionCreateEvent implements Event {
    private final Faction faction;
    private final Instant timestamp;

    public FactionCreateEvent(final Faction faction) {
        this.faction = Objects.requireNonNull(faction, "faction");
        this.timestamp = Instant.now();
    }

    public Faction getFaction() {
        return faction;
    }

    @Override
    public Instant getTimestamp() {
        return timestamp;
    }
}

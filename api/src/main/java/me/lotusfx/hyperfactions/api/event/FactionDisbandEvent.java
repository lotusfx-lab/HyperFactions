package me.lotusfx.hyperfactions.api.event;

import me.lotusfx.hyperfactions.api.model.Faction;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Published after a faction is disbanded.
 */
public final class FactionDisbandEvent implements Event {
    private final UUID factionId;
    private final String name;
    private final UUID actorId;
    private final Instant timestamp;

    public FactionDisbandEvent(final UUID factionId, final String name, final UUID actorId) {
        this.factionId = Objects.requireNonNull(factionId, "factionId");
        this.name = Objects.requireNonNull(name, "name");
        this.actorId = actorId;
        this.timestamp = Instant.now();
    }

    public UUID getFactionId() {
        return factionId;
    }

    public String getName() {
        return name;
    }

    public UUID getActorId() {
        return actorId;
    }

    @Override
    public Instant getTimestamp() {
        return timestamp;
    }
}

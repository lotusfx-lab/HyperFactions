package me.lotusfx.hyperfactions.api.event;

import me.lotusfx.hyperfactions.api.model.FactionRelation;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Published after a relation changes.
 */
public final class RelationChangeEvent implements Event {
    private final UUID factionId;
    private final UUID otherFactionId;
    private final FactionRelation relation;
    private final Instant timestamp;

    public RelationChangeEvent(final UUID factionId, final UUID otherFactionId,
                               final FactionRelation relation) {
        this.factionId = Objects.requireNonNull(factionId, "factionId");
        this.otherFactionId = Objects.requireNonNull(otherFactionId, "otherFactionId");
        this.relation = Objects.requireNonNull(relation, "relation");
        this.timestamp = Instant.now();
    }

    public UUID getFactionId() {
        return factionId;
    }

    public UUID getOtherFactionId() {
        return otherFactionId;
    }

    public FactionRelation getRelation() {
        return relation;
    }

    @Override
    public Instant getTimestamp() {
        return timestamp;
    }
}

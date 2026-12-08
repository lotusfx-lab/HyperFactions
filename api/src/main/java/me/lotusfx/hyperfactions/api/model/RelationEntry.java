package me.lotusfx.hyperfactions.api.model;

import java.util.Objects;
import java.util.UUID;

/**
 * One directional row of a symmetric relation. Storage normalizes the faction pair so
 * only one row exists per pair.
 */
public final class RelationEntry {
    private final UUID factionId;
    private final UUID otherFactionId;
    private final FactionRelation relation;
    private final java.time.Instant since;

    public RelationEntry(final UUID factionId, final UUID otherFactionId,
                         final FactionRelation relation, final java.time.Instant since) {
        this.factionId = Objects.requireNonNull(factionId, "factionId");
        this.otherFactionId = Objects.requireNonNull(otherFactionId, "otherFactionId");
        this.relation = Objects.requireNonNull(relation, "relation");
        this.since = since == null ? java.time.Instant.now() : since;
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

    public java.time.Instant getSince() {
        return since;
    }
}

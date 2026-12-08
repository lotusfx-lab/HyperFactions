package me.lotusfx.hyperfactions.api.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A named faction home. Factions may have more than one, subject to upgrade limits.
 */
public final class FactionHome {
    private final UUID id;
    private final UUID factionId;
    private final String name;
    private final Location location;
    private final UUID createdBy;
    private final Instant createdAt;

    public FactionHome(final UUID id, final UUID factionId, final String name,
                       final Location location, final UUID createdBy, final Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.factionId = Objects.requireNonNull(factionId, "factionId");
        this.name = Objects.requireNonNull(name, "name");
        this.location = Objects.requireNonNull(location, "location");
        this.createdBy = createdBy;
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getFactionId() {
        return factionId;
    }

    public String getName() {
        return name;
    }

    public Location getLocation() {
        return location;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(final Object other) {
        return this == other || other instanceof FactionHome && id.equals(((FactionHome) other).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}

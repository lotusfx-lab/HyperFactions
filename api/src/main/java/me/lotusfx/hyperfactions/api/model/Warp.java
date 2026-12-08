package me.lotusfx.hyperfactions.api.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A faction warp. Password hashes are PBKDF2 strings; plaintext passwords are never kept.
 */
public final class Warp {
    private final UUID factionId;
    private final String name;
    private final Location location;
    private final String passwordHash;
    private final BigDecimal cost;
    private final UUID createdBy;
    private final Instant createdAt;

    private Warp(final Builder builder) {
        this.factionId = Objects.requireNonNull(builder.factionId, "factionId");
        this.name = Objects.requireNonNull(builder.name, "name");
        this.location = Objects.requireNonNull(builder.location, "location");
        this.passwordHash = builder.passwordHash;
        this.cost = builder.cost == null ? BigDecimal.ZERO : builder.cost;
        this.createdBy = builder.createdBy;
        this.createdAt = builder.createdAt == null ? Instant.now() : builder.createdAt;
    }

    public static Builder builder() {
        return new Builder();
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

    public boolean isPasswordProtected() {
        return passwordHash != null && !passwordHash.isEmpty();
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Builder toBuilder() {
        return new Builder()
                .factionId(factionId)
                .name(name)
                .location(location)
                .passwordHash(passwordHash)
                .cost(cost)
                .createdBy(createdBy)
                .createdAt(createdAt);
    }

    public static final class Builder {
        private UUID factionId;
        private String name;
        private Location location;
        private String passwordHash;
        private BigDecimal cost = BigDecimal.ZERO;
        private UUID createdBy;
        private Instant createdAt = Instant.now();

        public Builder factionId(final UUID value) {
            this.factionId = value;
            return this;
        }

        public Builder name(final String value) {
            this.name = value;
            return this;
        }

        public Builder location(final Location value) {
            this.location = value;
            return this;
        }

        public Builder passwordHash(final String value) {
            this.passwordHash = value;
            return this;
        }

        public Builder cost(final BigDecimal value) {
            this.cost = value;
            return this;
        }

        public Builder createdBy(final UUID value) {
            this.createdBy = value;
            return this;
        }

        public Builder createdAt(final Instant value) {
            this.createdAt = value;
            return this;
        }

        public Warp build() {
            return new Warp(this);
        }
    }
}

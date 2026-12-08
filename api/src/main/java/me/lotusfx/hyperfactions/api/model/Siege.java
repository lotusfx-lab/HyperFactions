package me.lotusfx.hyperfactions.api.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A siege against one claim during a war.
 */
public final class Siege {
    private final UUID id;
    private final UUID warId;
    private final UUID attackerId;
    private final UUID defenderId;
    private final ChunkKey claim;
    private final SiegeState state;
    private final Instant startedAt;
    private final Instant endsAt;
    private final double progress;

    private Siege(final Builder builder) {
        this.id = builder.id == null ? UUID.randomUUID() : builder.id;
        this.warId = Objects.requireNonNull(builder.warId, "warId");
        this.attackerId = Objects.requireNonNull(builder.attackerId, "attackerId");
        this.defenderId = Objects.requireNonNull(builder.defenderId, "defenderId");
        this.claim = Objects.requireNonNull(builder.claim, "claim");
        this.state = builder.state == null ? SiegeState.ACTIVE : builder.state;
        this.startedAt = builder.startedAt == null ? Instant.now() : builder.startedAt;
        this.endsAt = builder.endsAt;
        this.progress = builder.progress;
    }

    public static Builder builder() {
        return new Builder();
    }

    public UUID getId() {
        return id;
    }

    public UUID getWarId() {
        return warId;
    }

    public UUID getAttackerId() {
        return attackerId;
    }

    public UUID getDefenderId() {
        return defenderId;
    }

    public ChunkKey getClaim() {
        return claim;
    }

    public SiegeState getState() {
        return state;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public double getProgress() {
        return progress;
    }

    public Builder toBuilder() {
        return new Builder()
                .id(id)
                .warId(warId)
                .attackerId(attackerId)
                .defenderId(defenderId)
                .claim(claim)
                .state(state)
                .startedAt(startedAt)
                .endsAt(endsAt)
                .progress(progress);
    }

    public static final class Builder {
        private UUID id;
        private UUID warId;
        private UUID attackerId;
        private UUID defenderId;
        private ChunkKey claim;
        private SiegeState state = SiegeState.ACTIVE;
        private Instant startedAt = Instant.now();
        private Instant endsAt;
        private double progress;

        public Builder id(final UUID value) {
            this.id = value;
            return this;
        }

        public Builder warId(final UUID value) {
            this.warId = value;
            return this;
        }

        public Builder attackerId(final UUID value) {
            this.attackerId = value;
            return this;
        }

        public Builder defenderId(final UUID value) {
            this.defenderId = value;
            return this;
        }

        public Builder claim(final ChunkKey value) {
            this.claim = value;
            return this;
        }

        public Builder state(final SiegeState value) {
            this.state = value;
            return this;
        }

        public Builder startedAt(final Instant value) {
            this.startedAt = value;
            return this;
        }

        public Builder endsAt(final Instant value) {
            this.endsAt = value;
            return this;
        }

        public Builder progress(final double value) {
            this.progress = value;
            return this;
        }

        public Siege build() {
            return new Siege(this);
        }
    }
}

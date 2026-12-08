package me.lotusfx.hyperfactions.api.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A declared war between two factions.
 */
public final class War {
    private final UUID id;
    private final UUID attackerId;
    private final UUID defenderId;
    private final WarState state;
    private final Instant startedAt;
    private final Instant endsAt;
    private final int attackerScore;
    private final int defenderScore;
    private final UUID winnerId;
    private final String reason;

    private War(final Builder builder) {
        this.id = builder.id == null ? UUID.randomUUID() : builder.id;
        this.attackerId = Objects.requireNonNull(builder.attackerId, "attackerId");
        this.defenderId = Objects.requireNonNull(builder.defenderId, "defenderId");
        this.state = builder.state == null ? WarState.DECLARED : builder.state;
        this.startedAt = builder.startedAt == null ? Instant.now() : builder.startedAt;
        this.endsAt = builder.endsAt;
        this.attackerScore = builder.attackerScore;
        this.defenderScore = builder.defenderScore;
        this.winnerId = builder.winnerId;
        this.reason = builder.reason == null ? "" : builder.reason;
    }

    public static Builder builder() {
        return new Builder();
    }

    public UUID getId() {
        return id;
    }

    public UUID getAttackerId() {
        return attackerId;
    }

    public UUID getDefenderId() {
        return defenderId;
    }

    public WarState getState() {
        return state;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public int getAttackerScore() {
        return attackerScore;
    }

    public int getDefenderScore() {
        return defenderScore;
    }

    public UUID getWinnerId() {
        return winnerId;
    }

    public String getReason() {
        return reason;
    }

    public Builder toBuilder() {
        return new Builder()
                .id(id)
                .attackerId(attackerId)
                .defenderId(defenderId)
                .state(state)
                .startedAt(startedAt)
                .endsAt(endsAt)
                .attackerScore(attackerScore)
                .defenderScore(defenderScore)
                .winnerId(winnerId)
                .reason(reason);
    }

    public static final class Builder {
        private UUID id;
        private UUID attackerId;
        private UUID defenderId;
        private WarState state = WarState.DECLARED;
        private Instant startedAt = Instant.now();
        private Instant endsAt;
        private int attackerScore;
        private int defenderScore;
        private UUID winnerId;
        private String reason = "";

        public Builder id(final UUID value) {
            this.id = value;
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

        public Builder state(final WarState value) {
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

        public Builder attackerScore(final int value) {
            this.attackerScore = value;
            return this;
        }

        public Builder defenderScore(final int value) {
            this.defenderScore = value;
            return this;
        }

        public Builder winnerId(final UUID value) {
            this.winnerId = value;
            return this;
        }

        public Builder reason(final String value) {
            this.reason = value;
            return this;
        }

        public War build() {
            return new War(this);
        }
    }
}

package me.lotusfx.hyperfactions.api.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Membership of one player in one faction, including the player-specific power value.
 */
public final class FactionMember {
    private final UUID factionId;
    private final UUID playerId;
    private final String lastKnownName;
    private final FactionRole role;
    private final Instant joinedAt;
    private final Instant lastSeen;
    private final double power;
    private final int kills;
    private final int deaths;
    private final long questPoints;

    private FactionMember(final Builder builder) {
        this.factionId = Objects.requireNonNull(builder.factionId, "factionId");
        this.playerId = Objects.requireNonNull(builder.playerId, "playerId");
        this.lastKnownName = builder.lastKnownName == null ? "" : builder.lastKnownName;
        this.role = builder.role == null ? FactionRole.MEMBER : builder.role;
        this.joinedAt = builder.joinedAt == null ? Instant.now() : builder.joinedAt;
        this.lastSeen = builder.lastSeen == null ? Instant.now() : builder.lastSeen;
        this.power = builder.power;
        this.kills = builder.kills;
        this.deaths = builder.deaths;
        this.questPoints = builder.questPoints;
    }

    public static Builder builder() {
        return new Builder();
    }

    public UUID getFactionId() {
        return factionId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getLastKnownName() {
        return lastKnownName;
    }

    public FactionRole getRole() {
        return role;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public Instant getLastSeen() {
        return lastSeen;
    }

    public double getPower() {
        return power;
    }

    public int getKills() {
        return kills;
    }

    public int getDeaths() {
        return deaths;
    }

    public long getQuestPoints() {
        return questPoints;
    }

    public double getKdr() {
        return deaths == 0 ? kills : (double) kills / deaths;
    }

    public Builder toBuilder() {
        return new Builder()
                .factionId(factionId)
                .playerId(playerId)
                .lastKnownName(lastKnownName)
                .role(role)
                .joinedAt(joinedAt)
                .lastSeen(lastSeen)
                .power(power)
                .kills(kills)
                .deaths(deaths)
                .questPoints(questPoints);
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof FactionMember)) {
            return false;
        }
        final FactionMember that = (FactionMember) other;
        return factionId.equals(that.factionId) && playerId.equals(that.playerId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(factionId, playerId);
    }

    @Override
    public String toString() {
        return "FactionMember{" + lastKnownName + ", " + role + ", " + factionId + '}';
    }

    public static final class Builder {
        private UUID factionId;
        private UUID playerId;
        private String lastKnownName = "";
        private FactionRole role = FactionRole.MEMBER;
        private Instant joinedAt = Instant.now();
        private Instant lastSeen = Instant.now();
        private double power;
        private int kills;
        private int deaths;
        private long questPoints;

        public Builder factionId(final UUID value) {
            this.factionId = value;
            return this;
        }

        public Builder playerId(final UUID value) {
            this.playerId = value;
            return this;
        }

        public Builder lastKnownName(final String value) {
            this.lastKnownName = value;
            return this;
        }

        public Builder role(final FactionRole value) {
            this.role = value;
            return this;
        }

        public Builder joinedAt(final Instant value) {
            this.joinedAt = value;
            return this;
        }

        public Builder lastSeen(final Instant value) {
            this.lastSeen = value;
            return this;
        }

        public Builder power(final double value) {
            this.power = value;
            return this;
        }

        public Builder kills(final int value) {
            this.kills = value;
            return this;
        }

        public Builder deaths(final int value) {
            this.deaths = value;
            return this;
        }

        public Builder questPoints(final long value) {
            this.questPoints = value;
            return this;
        }

        public FactionMember build() {
            return new FactionMember(this);
        }
    }
}

package me.lotusfx.hyperfactions.api.model;

import java.util.Objects;
import java.util.UUID;

/**
 * One row of a computed leaderboard.
 */
public final class LeaderboardEntry {
    private final int rank;
    private final UUID factionId;
    private final String name;
    private final double value;

    public LeaderboardEntry(final int rank, final UUID factionId, final String name,
                            final double value) {
        this.rank = rank;
        this.factionId = Objects.requireNonNull(factionId, "factionId");
        this.name = Objects.requireNonNull(name, "name");
        this.value = value;
    }

    public int getRank() {
        return rank;
    }

    public UUID getFactionId() {
        return factionId;
    }

    public String getName() {
        return name;
    }

    public double getValue() {
        return value;
    }
}

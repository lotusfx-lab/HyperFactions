package me.lotusfx.hyperfactions.api.event;

import me.lotusfx.hyperfactions.api.model.Claim;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Published when a chunk is claimed or unclaimed.
 */
public final class ClaimChangeEvent implements Event {
    private final Claim claim;
    private final boolean claimed;
    private final UUID actorId;
    private final Instant timestamp;

    public ClaimChangeEvent(final Claim claim, final boolean claimed, final UUID actorId) {
        this.claim = Objects.requireNonNull(claim, "claim");
        this.claimed = claimed;
        this.actorId = actorId;
        this.timestamp = Instant.now();
    }

    public Claim getClaim() {
        return claim;
    }

    public boolean isClaimed() {
        return claimed;
    }

    public UUID getActorId() {
        return actorId;
    }

    @Override
    public Instant getTimestamp() {
        return timestamp;
    }
}

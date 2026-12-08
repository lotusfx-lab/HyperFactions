package me.lotusfx.hyperfactions.api.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A pending invitation for a player to join a faction.
 */
public final class Invite {
    private final UUID factionId;
    private final UUID playerId;
    private final UUID invitedBy;
    private final Instant createdAt;
    private final Instant expiresAt;

    public Invite(final UUID factionId, final UUID playerId, final UUID invitedBy,
                  final Instant createdAt, final Instant expiresAt) {
        this.factionId = Objects.requireNonNull(factionId, "factionId");
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.invitedBy = invitedBy;
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
    }

    public UUID getFactionId() {
        return factionId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public UUID getInvitedBy() {
        return invitedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public boolean isExpired(final Instant now) {
        return !expiresAt.isAfter(now);
    }
}

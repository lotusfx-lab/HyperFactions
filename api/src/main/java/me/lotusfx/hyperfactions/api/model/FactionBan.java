package me.lotusfx.hyperfactions.api.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A faction-level ban. The player may still be a member if banned after joining; services
 * remove membership when a ban is created.
 */
public final class FactionBan {
    private final UUID factionId;
    private final UUID playerId;
    private final UUID bannedBy;
    private final String reason;
    private final Instant createdAt;
    private final Instant expiresAt;

    public FactionBan(final UUID factionId, final UUID playerId, final UUID bannedBy,
                      final String reason, final Instant createdAt, final Instant expiresAt) {
        this.factionId = Objects.requireNonNull(factionId, "factionId");
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.bannedBy = bannedBy;
        this.reason = reason == null ? "" : reason;
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
        this.expiresAt = expiresAt;
    }

    public UUID getFactionId() {
        return factionId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public UUID getBannedBy() {
        return bannedBy;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public boolean isActive(final Instant now) {
        return expiresAt == null || expiresAt.isAfter(now);
    }
}

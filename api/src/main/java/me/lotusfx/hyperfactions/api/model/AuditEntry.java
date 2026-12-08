package me.lotusfx.hyperfactions.api.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Audit log row for administrative and economy actions.
 */
public final class AuditEntry {
    private final long id;
    private final UUID actorId;
    private final String action;
    private final String target;
    private final String details;
    private final Instant createdAt;

    public AuditEntry(final long id, final UUID actorId, final String action,
                      final String target, final String details, final Instant createdAt) {
        this.id = id;
        this.actorId = actorId;
        this.action = Objects.requireNonNull(action, "action");
        this.target = target == null ? "" : target;
        this.details = details == null ? "" : details;
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
    }

    public long getId() {
        return id;
    }

    public UUID getActorId() {
        return actorId;
    }

    public String getAction() {
        return action;
    }

    public String getTarget() {
        return target;
    }

    public String getDetails() {
        return details;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

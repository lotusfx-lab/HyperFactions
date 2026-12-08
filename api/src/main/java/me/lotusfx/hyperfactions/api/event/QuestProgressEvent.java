package me.lotusfx.hyperfactions.api.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Published when a player's quest progress changes. The bus is synchronous, so listeners
 * must be quick.
 */
public final class QuestProgressEvent implements Event {
    private final UUID ownerId;
    private final String questId;
    private final int objectiveIndex;
    private final long progress;
    private final long required;
    private final Instant timestamp;

    public QuestProgressEvent(final UUID ownerId, final String questId, final int objectiveIndex,
                              final long progress, final long required) {
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.questId = Objects.requireNonNull(questId, "questId");
        this.objectiveIndex = objectiveIndex;
        this.progress = progress;
        this.required = required;
        this.timestamp = Instant.now();
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getQuestId() {
        return questId;
    }

    public int getObjectiveIndex() {
        return objectiveIndex;
    }

    public long getProgress() {
        return progress;
    }

    public long getRequired() {
        return required;
    }

    @Override
    public Instant getTimestamp() {
        return timestamp;
    }
}

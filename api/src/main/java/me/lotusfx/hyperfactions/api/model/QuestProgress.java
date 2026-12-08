package me.lotusfx.hyperfactions.api.model;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Persisted progress of one quest for one owner. Objective progress is keyed by the
 * objective index in the definition.
 */
public final class QuestProgress {
    private final UUID ownerId;
    private final String questId;
    private final QuestState state;
    private final Map<Integer, Long> objectives;
    private final Instant startedAt;
    private final Instant completedAt;
    private final Instant claimedAt;

    private QuestProgress(final Builder builder) {
        this.ownerId = Objects.requireNonNull(builder.ownerId, "ownerId");
        this.questId = Objects.requireNonNull(builder.questId, "questId");
        this.state = builder.state == null ? QuestState.ACTIVE : builder.state;
        this.objectives = Collections.unmodifiableMap(new LinkedHashMap<>(builder.objectives));
        this.startedAt = builder.startedAt == null ? Instant.now() : builder.startedAt;
        this.completedAt = builder.completedAt;
        this.claimedAt = builder.claimedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getQuestId() {
        return questId;
    }

    public QuestState getState() {
        return state;
    }

    public Map<Integer, Long> getObjectives() {
        return objectives;
    }

    public long getProgress(final int index) {
        return objectives.getOrDefault(index, 0L);
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getClaimedAt() {
        return claimedAt;
    }

    public Builder toBuilder() {
        return new Builder()
                .ownerId(ownerId)
                .questId(questId)
                .state(state)
                .objectives(objectives)
                .startedAt(startedAt)
                .completedAt(completedAt)
                .claimedAt(claimedAt);
    }

    public boolean isComplete(final QuestDefinition definition) {
        for (int i = 0; i < definition.getObjectives().size(); i++) {
            if (getProgress(i) < definition.getObjectives().get(i).getAmount()) {
                return false;
            }
        }
        return true;
    }

    public static final class Builder {
        private UUID ownerId;
        private String questId;
        private QuestState state = QuestState.ACTIVE;
        private Map<Integer, Long> objectives = new LinkedHashMap<>();
        private Instant startedAt = Instant.now();
        private Instant completedAt;
        private Instant claimedAt;

        public Builder ownerId(final UUID value) {
            this.ownerId = value;
            return this;
        }

        public Builder questId(final String value) {
            this.questId = value;
            return this;
        }

        public Builder state(final QuestState value) {
            this.state = value;
            return this;
        }

        public Builder objectives(final Map<Integer, Long> value) {
            this.objectives = new LinkedHashMap<>(value);
            return this;
        }

        public Builder objective(final int index, final long value) {
            this.objectives.put(index, value);
            return this;
        }

        public Builder startedAt(final Instant value) {
            this.startedAt = value;
            return this;
        }

        public Builder completedAt(final Instant value) {
            this.completedAt = value;
            return this;
        }

        public Builder claimedAt(final Instant value) {
            this.claimedAt = value;
            return this;
        }

        public QuestProgress build() {
            return new QuestProgress(this);
        }
    }
}

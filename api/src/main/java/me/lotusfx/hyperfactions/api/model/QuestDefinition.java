package me.lotusfx.hyperfactions.api.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable quest definition loaded from {@code quests/*.yml}.
 */
public final class QuestDefinition {
    private final String id;
    private final String name;
    private final String description;
    private final String icon;
    private final String category;
    private final QuestScope scope;
    private final boolean repeatable;
    private final long cooldownSeconds;
    private final int requiredLevel;
    private final List<QuestObjective> objectives;
    private final List<QuestReward> rewards;
    private final boolean enabled;
    private final int sortOrder;

    private QuestDefinition(final Builder builder) {
        this.id = Objects.requireNonNull(builder.id, "id");
        this.name = Objects.requireNonNull(builder.name, "name");
        this.description = builder.description == null ? "" : builder.description;
        this.icon = builder.icon == null ? "PAPER" : builder.icon;
        this.category = builder.category == null ? "general" : builder.category;
        this.scope = builder.scope == null ? QuestScope.PLAYER : builder.scope;
        this.repeatable = builder.repeatable;
        this.cooldownSeconds = builder.cooldownSeconds;
        this.requiredLevel = builder.requiredLevel;
        this.objectives = Collections.unmodifiableList(new ArrayList<>(builder.objectives));
        this.rewards = Collections.unmodifiableList(new ArrayList<>(builder.rewards));
        this.enabled = builder.enabled;
        this.sortOrder = builder.sortOrder;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getIcon() {
        return icon;
    }

    public String getCategory() {
        return category;
    }

    public QuestScope getScope() {
        return scope;
    }

    public boolean isRepeatable() {
        return repeatable;
    }

    public long getCooldownSeconds() {
        return cooldownSeconds;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    public List<QuestObjective> getObjectives() {
        return objectives;
    }

    public List<QuestReward> getRewards() {
        return rewards;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public static final class Builder {
        private String id;
        private String name;
        private String description = "";
        private String icon = "PAPER";
        private String category = "general";
        private QuestScope scope = QuestScope.PLAYER;
        private boolean repeatable;
        private long cooldownSeconds;
        private int requiredLevel;
        private List<QuestObjective> objectives = new ArrayList<>();
        private List<QuestReward> rewards = new ArrayList<>();
        private boolean enabled = true;
        private int sortOrder;

        public Builder id(final String value) {
            this.id = value;
            return this;
        }

        public Builder name(final String value) {
            this.name = value;
            return this;
        }

        public Builder description(final String value) {
            this.description = value;
            return this;
        }

        public Builder icon(final String value) {
            this.icon = value;
            return this;
        }

        public Builder category(final String value) {
            this.category = value;
            return this;
        }

        public Builder scope(final QuestScope value) {
            this.scope = value;
            return this;
        }

        public Builder repeatable(final boolean value) {
            this.repeatable = value;
            return this;
        }

        public Builder cooldownSeconds(final long value) {
            this.cooldownSeconds = value;
            return this;
        }

        public Builder requiredLevel(final int value) {
            this.requiredLevel = value;
            return this;
        }

        public Builder objectives(final List<QuestObjective> value) {
            this.objectives = new ArrayList<>(value);
            return this;
        }

        public Builder objective(final QuestObjective value) {
            this.objectives.add(value);
            return this;
        }

        public Builder rewards(final List<QuestReward> value) {
            this.rewards = new ArrayList<>(value);
            return this;
        }

        public Builder reward(final QuestReward value) {
            this.rewards.add(value);
            return this;
        }

        public Builder enabled(final boolean value) {
            this.enabled = value;
            return this;
        }

        public Builder sortOrder(final int value) {
            this.sortOrder = value;
            return this;
        }

        public QuestDefinition build() {
            if (objectives.isEmpty()) {
                throw new IllegalStateException("quest " + id + " has no objectives");
            }
            return new QuestDefinition(this);
        }
    }
}

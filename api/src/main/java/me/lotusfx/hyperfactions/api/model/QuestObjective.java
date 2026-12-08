package me.lotusfx.hyperfactions.api.model;

import java.util.Objects;

/**
 * One objective in a quest definition. {@code target} is a material, entity type, or
 * free-form key depending on the objective type.
 */
public final class QuestObjective {
    private final ObjectiveType type;
    private final String target;
    private final long amount;
    private final String description;

    public QuestObjective(final ObjectiveType type, final String target, final long amount,
                          final String description) {
        this.type = Objects.requireNonNull(type, "type");
        this.target = target == null ? "" : target;
        if (amount <= 0) {
            throw new IllegalArgumentException("objective amount must be positive");
        }
        this.amount = amount;
        this.description = description == null ? "" : description;
    }

    public ObjectiveType getType() {
        return type;
    }

    public String getTarget() {
        return target;
    }

    public long getAmount() {
        return amount;
    }

    public String getDescription() {
        return description;
    }

    public boolean matches(final ObjectiveType candidate, final String candidateTarget) {
        if (type != candidate) {
            return false;
        }
        if (target.isEmpty() || target.equalsIgnoreCase("*")) {
            return true;
        }
        return target.equalsIgnoreCase(candidateTarget);
    }
}

package me.lotusfx.hyperfactions.api.model;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Definition of a faction upgrade. Effects are keys such as {@code max-claims},
 * {@code power-bonus}, {@code bank-interest}, {@code warp-slots} or {@code home-slots}.
 */
public final class UpgradeDefinition {
    private final String id;
    private final String name;
    private final String description;
    private final String icon;
    private final int maxLevel;
    private final BigDecimal baseCost;
    private final BigDecimal costMultiplier;
    private final int requiredLevel;
    private final Map<String, Double> effects;
    private final boolean enabled;

    private UpgradeDefinition(final Builder builder) {
        this.id = Objects.requireNonNull(builder.id, "id");
        this.name = Objects.requireNonNull(builder.name, "name");
        this.description = builder.description == null ? "" : builder.description;
        this.icon = builder.icon == null ? "EXPERIENCE_BOTTLE" : builder.icon;
        this.maxLevel = builder.maxLevel;
        this.baseCost = builder.baseCost;
        this.costMultiplier = builder.costMultiplier;
        this.requiredLevel = builder.requiredLevel;
        this.effects = Collections.unmodifiableMap(new LinkedHashMap<>(builder.effects));
        this.enabled = builder.enabled;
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

    public int getMaxLevel() {
        return maxLevel;
    }

    public BigDecimal getBaseCost() {
        return baseCost;
    }

    public BigDecimal getCostMultiplier() {
        return costMultiplier;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    public Map<String, Double> getEffects() {
        return effects;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public BigDecimal costAt(final int targetLevel) {
        if (targetLevel <= 0) {
            return BigDecimal.ZERO;
        }
        return baseCost.multiply(costMultiplier.pow(targetLevel - 1));
    }

    public double valueAt(final String key, final int level) {
        final Double perLevel = effects.get(key);
        return perLevel == null ? 0.0 : perLevel * level;
    }

    public static final class Builder {
        private String id;
        private String name;
        private String description = "";
        private String icon = "EXPERIENCE_BOTTLE";
        private int maxLevel = 1;
        private BigDecimal baseCost = BigDecimal.ZERO;
        private BigDecimal costMultiplier = BigDecimal.ONE;
        private int requiredLevel;
        private Map<String, Double> effects = new LinkedHashMap<>();
        private boolean enabled = true;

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

        public Builder maxLevel(final int value) {
            this.maxLevel = value;
            return this;
        }

        public Builder baseCost(final BigDecimal value) {
            this.baseCost = value;
            return this;
        }

        public Builder costMultiplier(final BigDecimal value) {
            this.costMultiplier = value;
            return this;
        }

        public Builder requiredLevel(final int value) {
            this.requiredLevel = value;
            return this;
        }

        public Builder effects(final Map<String, Double> value) {
            this.effects = new LinkedHashMap<>(value);
            return this;
        }

        public Builder effect(final String key, final double value) {
            this.effects.put(key, value);
            return this;
        }

        public Builder enabled(final boolean value) {
            this.enabled = value;
            return this;
        }

        public UpgradeDefinition build() {
            return new UpgradeDefinition(this);
        }
    }
}

package me.lotusfx.hyperfactions.api.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * A faction and its persisted state. Instances are immutable; use {@link #toBuilder()}
 * to create an updated copy.
 */
public final class Faction {
    private final UUID id;
    private final String name;
    private final String tag;
    private final String description;
    private final String color;
    private final String motd;
    private final UUID leaderId;
    private final Location home;
    private final Instant createdAt;
    private final boolean open;
    private final double powerBoost;
    private final Instant shieldUntil;
    private final int level;
    private final long experience;
    private final BigDecimal taxRate;
    private final Map<String, String> flags;
    private final long version;

    private Faction(final Builder builder) {
        this.id = Objects.requireNonNull(builder.id, "id");
        this.name = Objects.requireNonNull(builder.name, "name");
        this.tag = builder.tag == null ? "" : builder.tag;
        this.description = builder.description == null ? "" : builder.description;
        this.color = builder.color == null ? "" : builder.color;
        this.motd = builder.motd == null ? "" : builder.motd;
        this.leaderId = Objects.requireNonNull(builder.leaderId, "leaderId");
        this.home = builder.home;
        this.createdAt = builder.createdAt == null ? Instant.now() : builder.createdAt;
        this.open = builder.open;
        this.powerBoost = builder.powerBoost;
        this.shieldUntil = builder.shieldUntil;
        this.level = builder.level;
        this.experience = builder.experience;
        this.taxRate = builder.taxRate == null ? BigDecimal.ZERO : builder.taxRate;
        this.flags = Collections.unmodifiableMap(new LinkedHashMap<>(builder.flags));
        this.version = builder.version;
    }

    public static Builder builder() {
        return new Builder();
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getTag() {
        return tag;
    }

    public String getDescription() {
        return description;
    }

    public String getColor() {
        return color;
    }

    public String getMotd() {
        return motd;
    }

    public UUID getLeaderId() {
        return leaderId;
    }

    public Location getHome() {
        return home;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isOpen() {
        return open;
    }

    public double getPowerBoost() {
        return powerBoost;
    }

    public Instant getShieldUntil() {
        return shieldUntil;
    }

    public int getLevel() {
        return level;
    }

    public long getExperience() {
        return experience;
    }

    public BigDecimal getTaxRate() {
        return taxRate;
    }

    public Map<String, String> getFlags() {
        return flags;
    }

    public long getVersion() {
        return version;
    }

    public String getDisplayName() {
        return tag.isEmpty() ? name : tag;
    }

    public boolean isShieldActive(final Instant now) {
        return shieldUntil != null && shieldUntil.isAfter(now);
    }

    public boolean flag(final String key, final boolean fallback) {
        final String value = flags.get(key);
        if (value == null) {
            return fallback;
        }
        return Boolean.parseBoolean(value);
    }

    public Builder toBuilder() {
        return new Builder()
                .id(id)
                .name(name)
                .tag(tag)
                .description(description)
                .color(color)
                .motd(motd)
                .leaderId(leaderId)
                .home(home)
                .createdAt(createdAt)
                .open(open)
                .powerBoost(powerBoost)
                .shieldUntil(shieldUntil)
                .level(level)
                .experience(experience)
                .taxRate(taxRate)
                .flags(flags)
                .version(version);
    }

    @Override
    public boolean equals(final Object other) {
        return this == other || other instanceof Faction && id.equals(((Faction) other).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Faction{" + name + ", " + id + '}';
    }

    public static final class Builder {
        private UUID id = UUID.randomUUID();
        private String name;
        private String tag = "";
        private String description = "";
        private String color = "";
        private String motd = "";
        private UUID leaderId;
        private Location home;
        private Instant createdAt = Instant.now();
        private boolean open;
        private double powerBoost;
        private Instant shieldUntil;
        private int level = 1;
        private long experience;
        private BigDecimal taxRate = BigDecimal.ZERO;
        private Map<String, String> flags = new LinkedHashMap<>();
        private long version;

        public Builder id(final UUID value) {
            this.id = value;
            return this;
        }

        public Builder name(final String value) {
            this.name = value;
            return this;
        }

        public Builder tag(final String value) {
            this.tag = value;
            return this;
        }

        public Builder description(final String value) {
            this.description = value;
            return this;
        }

        public Builder color(final String value) {
            this.color = value;
            return this;
        }

        public Builder motd(final String value) {
            this.motd = value;
            return this;
        }

        public Builder leaderId(final UUID value) {
            this.leaderId = value;
            return this;
        }

        public Builder home(final Location value) {
            this.home = value;
            return this;
        }

        public Builder createdAt(final Instant value) {
            this.createdAt = value;
            return this;
        }

        public Builder open(final boolean value) {
            this.open = value;
            return this;
        }

        public Builder powerBoost(final double value) {
            this.powerBoost = value;
            return this;
        }

        public Builder shieldUntil(final Instant value) {
            this.shieldUntil = value;
            return this;
        }

        public Builder level(final int value) {
            this.level = value;
            return this;
        }

        public Builder experience(final long value) {
            this.experience = value;
            return this;
        }

        public Builder taxRate(final BigDecimal value) {
            this.taxRate = value;
            return this;
        }

        public Builder flags(final Map<String, String> value) {
            this.flags = value == null ? new LinkedHashMap<>() : new LinkedHashMap<>(value);
            return this;
        }

        public Builder flag(final String key, final String value) {
            if (value == null) {
                flags.remove(key);
            } else {
                flags.put(key, value);
            }
            return this;
        }

        public Builder version(final long value) {
            this.version = value;
            return this;
        }

        public Faction build() {
            return new Faction(this);
        }
    }
}

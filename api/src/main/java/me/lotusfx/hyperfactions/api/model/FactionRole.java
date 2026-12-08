package me.lotusfx.hyperfactions.api.model;

/**
 * Role of a player inside a faction. Roles are ordered from most to least powerful.
 */
public enum FactionRole {
    LEADER(4),
    OFFICER(3),
    MEMBER(2),
    RECRUIT(1);

    private final int weight;

    FactionRole(final int weight) {
        this.weight = weight;
    }

    public int getWeight() {
        return weight;
    }

    public boolean atLeast(final FactionRole other) {
        return weight >= other.weight;
    }

    public boolean isAtMost(final FactionRole other) {
        return weight <= other.weight;
    }

    public static FactionRole parse(final String value, final FactionRole fallback) {
        if (value == null) {
            return fallback;
        }
        for (final FactionRole role : values()) {
            if (role.name().equalsIgnoreCase(value.trim())) {
                return role;
            }
        }
        return fallback;
    }
}

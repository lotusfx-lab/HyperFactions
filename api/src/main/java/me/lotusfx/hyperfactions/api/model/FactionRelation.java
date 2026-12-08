package me.lotusfx.hyperfactions.api.model;

/**
 * Diplomatic relation between two factions. Relations are symmetric.
 */
public enum FactionRelation {
    SELF,
    ALLY,
    TRUCE,
    NEUTRAL,
    ENEMY;

    public boolean isFriendly() {
        return this == SELF || this == ALLY || this == TRUCE;
    }

    public boolean isHostile() {
        return this == ENEMY;
    }

    public static FactionRelation parse(final String value, final FactionRelation fallback) {
        if (value == null) {
            return fallback;
        }
        for (final FactionRelation relation : values()) {
            if (relation.name().equalsIgnoreCase(value.trim())) {
                return relation;
            }
        }
        return fallback;
    }
}

package me.lotusfx.hyperfactions.api.model;

/**
 * Per-claim toggles. Every flag is tri-state and falls back to the faction/server default.
 */
public enum ClaimFlag {
    PVP,
    EXPLOSIONS,
    FIRE_SPREAD,
    MOB_GRIEFING,
    BUILD,
    BREAK,
    CONTAINERS,
    INTERACT,
    ENTRY,
    MONSTER_SPAWNING,
    ANIMAL_SPAWNING,
    TELEPORT
}

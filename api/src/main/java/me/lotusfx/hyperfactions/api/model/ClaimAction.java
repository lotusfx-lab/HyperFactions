package me.lotusfx.hyperfactions.api.model;

/**
 * A protected action evaluated against a claim. Platform adapters translate native
 * events into one of these actions.
 */
public enum ClaimAction {
    BUILD,
    BREAK,
    CONTAINER,
    INTERACT,
    PVP,
    EXPLOSION,
    FIRE_SPREAD,
    MOB_GRIEFING,
    ENTRY,
    TELEPORT,
    ANIMAL_SPAWN,
    MONSTER_SPAWN
}

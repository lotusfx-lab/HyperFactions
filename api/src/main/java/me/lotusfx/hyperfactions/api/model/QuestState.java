package me.lotusfx.hyperfactions.api.model;

/**
 * Lifecycle of a quest for one owner (player or faction).
 */
public enum QuestState {
    NOT_STARTED,
    ACTIVE,
    COMPLETED,
    CLAIMED,
    EXPIRED
}

package me.lotusfx.hyperfactions.api.service;

/**
 * Outcome of a service mutation. The enum name maps to the message key
 * {@code result.<lower-case-name>} in language files.
 */
public enum OperationResult {
    SUCCESS,
    NO_FACTION,
    ALREADY_IN_FACTION,
    NOT_IN_FACTION,
    NO_PERMISSION,
    INSUFFICIENT_FUNDS,
    INSUFFICIENT_POWER,
    ALREADY_CLAIMED,
    NOT_CLAIMED,
    TOO_FAR,
    LIMIT_REACHED,
    COOLDOWN,
    INVALID_NAME,
    NAME_TAKEN,
    TARGET_NOT_FOUND,
    DISABLED,
    SHIELDED,
    AT_WAR,
    NOT_AT_WAR,
    FULL,
    ERROR;

    public boolean isSuccess() {
        return this == SUCCESS;
    }

    public String messageKey() {
        return "result." + name().toLowerCase(java.util.Locale.ROOT);
    }
}

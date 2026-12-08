package me.lotusfx.hyperfactions.api.util;

/**
 * Represents the result of an operation.
 * Used by ActionResult to indicate success or failure.
 * 
 * @author lotusfx-lab
 * @version 1.0.0
 */
public enum OperationResult {
    SUCCESS,
    ERROR,
    CANCELLED,
    COOLDOWN,
    FAILURE
}

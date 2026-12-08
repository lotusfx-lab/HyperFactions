package me.lotusfx.hyperfactions.core.config;

/**
 * Raised when a configuration file cannot be parsed or fails validation.
 */
public class ConfigException extends RuntimeException {
    public ConfigException(final String message) {
        super(message);
    }

    public ConfigException(final String message, final Throwable cause) {
        super(message, cause);
    }
}

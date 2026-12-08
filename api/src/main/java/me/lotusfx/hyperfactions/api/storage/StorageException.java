package me.lotusfx.hyperfactions.api.storage;

/**
 * Unchecked failure from a storage implementation. The cause should always be preserved.
 */
public class StorageException extends RuntimeException {
    public StorageException(final String message) {
        super(message);
    }

    public StorageException(final String message, final Throwable cause) {
        super(message, cause);
    }
}

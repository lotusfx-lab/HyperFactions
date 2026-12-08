package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.model.AuditEntry;
import me.lotusfx.hyperfactions.api.service.AuditService;
import me.lotusfx.hyperfactions.api.storage.Storage;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Writes administrator and economy actions to the persistent audit log without blocking
 * the calling service.
 */
public final class AuditServiceImpl implements AuditService {
    private final Storage storage;
    private final Logger logger;

    public AuditServiceImpl(final Storage storage, final Logger logger) {
        this.storage = storage;
        this.logger = logger;
    }

    @Override
    public CompletableFuture<Void> log(final UUID actorId, final String action, final String target,
                                       final String details) {
        final AuditEntry entry = new AuditEntry(0L, actorId, action, target, details, Instant.now());
        return storage.audit().append(entry)
                .thenApply(id -> (Void) null)
                .exceptionally(error -> {
                    logger.log(Level.WARNING, "Could not append audit entry " + action, error);
                    return null;
                });
    }
}

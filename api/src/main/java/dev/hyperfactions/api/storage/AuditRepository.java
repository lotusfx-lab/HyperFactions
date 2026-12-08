package dev.hyperfactions.api.storage;

import dev.hyperfactions.api.model.AuditEntry;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Persistence contract for the audit log.
 */
public interface AuditRepository {
    CompletableFuture<Long> append(AuditEntry entry);

    CompletableFuture<List<AuditEntry>> findRecent(int limit);

    CompletableFuture<List<AuditEntry>> findForTarget(String target, int limit);
}

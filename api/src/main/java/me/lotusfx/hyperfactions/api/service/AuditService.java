package me.lotusfx.hyperfactions.api.service;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Administrative audit trail.
 */
public interface AuditService {
    CompletableFuture<Void> log(UUID actorId, String action, String target, String details);
}

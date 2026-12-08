package me.lotusfx.hyperfactions.api.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable ledger entry for an economy mutation.
 */
public final class Transaction {
    private final UUID id;
    private final AccountType accountType;
    private final String ownerId;
    private final Money amount;
    private final Money balanceAfter;
    private final String reason;
    private final UUID actorId;
    private final Instant createdAt;

    public Transaction(final UUID id, final AccountType accountType, final String ownerId,
                       final Money amount, final Money balanceAfter, final String reason,
                       final UUID actorId, final Instant createdAt) {
        this.id = id == null ? UUID.randomUUID() : id;
        this.accountType = Objects.requireNonNull(accountType, "accountType");
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.amount = Objects.requireNonNull(amount, "amount");
        this.balanceAfter = Objects.requireNonNull(balanceAfter, "balanceAfter");
        this.reason = reason == null ? "" : reason;
        this.actorId = actorId;
        this.createdAt = createdAt == null ? Instant.now() : createdAt;
    }

    public UUID getId() {
        return id;
    }

    public AccountType getAccountType() {
        return accountType;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public Money getAmount() {
        return amount;
    }

    public Money getBalanceAfter() {
        return balanceAfter;
    }

    public String getReason() {
        return reason;
    }

    public UUID getActorId() {
        return actorId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

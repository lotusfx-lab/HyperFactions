package me.lotusfx.hyperfactions.api.event;

import me.lotusfx.hyperfactions.api.model.Money;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Published after an economy mutation commits.
 */
public final class EconomyTransactionEvent implements Event {
    private final UUID transactionId;
    private final me.lotusfx.hyperfactions.api.model.AccountType accountType;
    private final String ownerId;
    private final Money amount;
    private final UUID actorId;
    private final Instant timestamp;

    public EconomyTransactionEvent(final UUID transactionId,
                                   final me.lotusfx.hyperfactions.api.model.AccountType accountType,
                                   final String ownerId, final Money amount,
                                   final UUID actorId) {
        this.transactionId = Objects.requireNonNull(transactionId, "transactionId");
        this.accountType = Objects.requireNonNull(accountType, "accountType");
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.amount = Objects.requireNonNull(amount, "amount");
        this.actorId = actorId;
        this.timestamp = Instant.now();
    }

    public UUID getTransactionId() {
        return transactionId;
    }

    public me.lotusfx.hyperfactions.api.model.AccountType getAccountType() {
        return accountType;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public Money getAmount() {
        return amount;
    }

    public UUID getActorId() {
        return actorId;
    }

    @Override
    public Instant getTimestamp() {
        return timestamp;
    }
}

package me.lotusfx.hyperfactions.api.model;

import java.util.Objects;

/**
 * Balance of one internal ledger account.
 */
public final class EconomyAccount {
    private final AccountType type;
    private final String ownerId;
    private final Money balance;
    private final long version;

    public EconomyAccount(final AccountType type, final String ownerId, final Money balance,
                          final long version) {
        this.type = Objects.requireNonNull(type, "type");
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.balance = Objects.requireNonNull(balance, "balance");
        this.version = version;
    }

    public AccountType getType() {
        return type;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public Money getBalance() {
        return balance;
    }

    public long getVersion() {
        return version;
    }
}

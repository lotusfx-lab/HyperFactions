package me.lotusfx.hyperfactions.api.storage;

import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.EconomyAccount;
import me.lotusfx.hyperfactions.api.model.Money;
import me.lotusfx.hyperfactions.api.model.Transaction;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Transactional ledger contract. Implementations must use a single database transaction
 * for every balance mutation and append the matching ledger row atomically.
 */
public interface EconomyRepository {
    CompletableFuture<EconomyAccount> getOrCreate(AccountType type, String ownerId, Money initial);

    CompletableFuture<Optional<EconomyAccount>> find(AccountType type, String ownerId);

    CompletableFuture<Transaction> deposit(AccountType type, String ownerId, Money amount,
                                          String reason, UUID actorId);

    /**
     * Returns empty when the account has insufficient funds. No ledger row is written on
     * failure.
     */
    CompletableFuture<Optional<Transaction>> withdraw(AccountType type, String ownerId, Money amount,
                                                      String reason, UUID actorId);

    /**
     * Atomically moves money between two internal accounts. Returns false when the source
     * has insufficient funds.
     */
    CompletableFuture<Boolean> transfer(AccountType fromType, String fromOwnerId,
                                        AccountType toType, String toOwnerId, Money amount,
                                        String reason, UUID actorId);

    CompletableFuture<List<Transaction>> history(AccountType type, String ownerId, int limit);

    CompletableFuture<Money> total(AccountType type, String currency);

    CompletableFuture<Long> count();
}

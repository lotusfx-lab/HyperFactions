package me.lotusfx.hyperfactions.api.service;

import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.Money;
import me.lotusfx.hyperfactions.api.model.Transaction;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Economy facade. Player balances may be delegated to Vault on Bukkit; faction and
 * server accounts always use the internal transactional ledger.
 */
public interface EconomyService {
    Money zero();

    String format(Money money);

    boolean isVaultBacked();

    CompletableFuture<Money> getBalance(AccountType type, String ownerId);

    CompletableFuture<ActionResult<Transaction>> deposit(AccountType type, String ownerId,
                                                          Money amount, String reason, UUID actorId);

    CompletableFuture<ActionResult<Transaction>> withdraw(AccountType type, String ownerId,
                                                           Money amount, String reason, UUID actorId);

    CompletableFuture<ActionResult<Void>> transfer(AccountType fromType, String fromOwnerId,
                                                    AccountType toType, String toOwnerId,
                                                    Money amount, String reason, UUID actorId);

    CompletableFuture<List<Transaction>> history(AccountType type, String ownerId, int limit);
}

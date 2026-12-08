package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.event.EconomyTransactionEvent;
import me.lotusfx.hyperfactions.api.event.EventBus;
import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.Money;
import me.lotusfx.hyperfactions.api.model.Transaction;
import me.lotusfx.hyperfactions.api.platform.EconomyProvider;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.service.ActionResult;
import me.lotusfx.hyperfactions.api.service.EconomyService;
import me.lotusfx.hyperfactions.api.service.OperationResult;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.core.config.Settings;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Economy facade. Player balances can be delegated to Vault; faction and server balances
 * always use the internal transactional ledger.
 */
public final class EconomyServiceImpl implements EconomyService {
    private final Storage storage;
    private final Platform platform;
    private final EventBus events;
    private final Executor executor;
    private final Logger logger;
    private volatile Settings.Economy settings;
    private final EconomyProvider provider;

    public EconomyServiceImpl(final Storage storage, final Platform platform, final EventBus events,
                              final Settings settings, final Executor executor, final Logger logger) {
        this.storage = storage;
        this.platform = platform;
        this.events = events;
        this.settings = settings.getEconomy();
        this.executor = executor;
        this.logger = logger;
        this.provider = platform.getEconomyProvider();
    }

    public void reload(final Settings settings) {
        this.settings = settings.getEconomy();
    }

    @Override
    public Money zero() {
        return Money.zero(settings.getCurrency());
    }

    @Override
    public String format(final Money money) {
        if (provider != null) {
            return provider.format(money.doubleValue());
        }
        return money.getAmount().toPlainString() + " " + money.getCurrency();
    }

    @Override
    public boolean isVaultBacked() {
        return provider != null;
    }

    @Override
    public CompletableFuture<Money> getBalance(final AccountType type, final String ownerId) {
        return CompletableFuture.supplyAsync(() -> {
            if (type == AccountType.PLAYER && provider != null) {
                try {
                    return Money.of(provider.getBalance(UUID.fromString(ownerId)), settings.getCurrency());
                } catch (IllegalArgumentException exception) {
                    return zero();
                }
            }
            try {
                return storage.economy().getOrCreate(type, ownerId, zero()).join().getBalance();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not read balance for " + type + " " + ownerId,
                        exception.getCause());
                return zero();
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Transaction>> deposit(final AccountType type,
                                                                final String ownerId,
                                                                final Money amount,
                                                                final String reason,
                                                                final UUID actorId) {
        return CompletableFuture.supplyAsync(() -> {
            if (amount == null || !amount.isPositive()) {
                return ActionResult.failure(OperationResult.ERROR);
            }
            if (type == AccountType.PLAYER && provider != null) {
                final UUID playerId;
                try {
                    playerId = UUID.fromString(ownerId);
                } catch (IllegalArgumentException exception) {
                    return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
                }
                final boolean success = provider.deposit(playerId, amount.doubleValue());
                if (!success) {
                    return ActionResult.failure(OperationResult.ERROR);
                }
                final Money balance = Money.of(provider.getBalance(playerId), settings.getCurrency());
                final Transaction transaction = synthetic(type, ownerId, amount, balance, reason, actorId);
                publish(transaction);
                return ActionResult.success(transaction);
            }
            try {
                final Transaction transaction = storage.economy()
                        .deposit(type, ownerId, amount, reason, actorId).join();
                publish(transaction);
                return ActionResult.success(transaction);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not deposit to " + ownerId, exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Transaction>> withdraw(final AccountType type,
                                                                 final String ownerId,
                                                                 final Money amount,
                                                                 final String reason,
                                                                 final UUID actorId) {
        return CompletableFuture.supplyAsync(() -> {
            if (amount == null || !amount.isPositive()) {
                return ActionResult.failure(OperationResult.ERROR);
            }
            if (type == AccountType.PLAYER && provider != null) {
                final UUID playerId;
                try {
                    playerId = UUID.fromString(ownerId);
                } catch (IllegalArgumentException exception) {
                    return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
                }
                if (!provider.withdraw(playerId, amount.doubleValue())) {
                    return ActionResult.failure(OperationResult.INSUFFICIENT_FUNDS);
                }
                final Money balance = Money.of(provider.getBalance(playerId), settings.getCurrency());
                final Transaction transaction = synthetic(type, ownerId, amount.negate(), balance,
                        reason, actorId);
                publish(transaction);
                return ActionResult.success(transaction);
            }
            try {
                final Optional<Transaction> transaction = storage.economy()
                        .withdraw(type, ownerId, amount, reason, actorId).join();
                if (!transaction.isPresent()) {
                    return ActionResult.failure(OperationResult.INSUFFICIENT_FUNDS);
                }
                publish(transaction.get());
                return ActionResult.success(transaction.get());
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not withdraw from " + ownerId, exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> transfer(final AccountType fromType,
                                                          final String fromOwnerId,
                                                          final AccountType toType,
                                                          final String toOwnerId,
                                                          final Money amount,
                                                          final String reason,
                                                          final UUID actorId) {
        return CompletableFuture.supplyAsync(() -> {
            if (amount == null || !amount.isPositive()) {
                return ActionResult.failure(OperationResult.ERROR);
            }
            if (fromType == AccountType.PLAYER && provider != null) {
                final ActionResult<Transaction> withdrawal = withdraw(fromType, fromOwnerId, amount,
                        reason, actorId).join();
                if (!withdrawal.isSuccess()) {
                    return ActionResult.failure(withdrawal.getResult());
                }
                final ActionResult<Transaction> deposit = deposit(toType, toOwnerId, amount,
                        reason, actorId).join();
                if (!deposit.isSuccess()) {
                    deposit(fromType, fromOwnerId, amount, "transfer-rollback", actorId).join();
                    return ActionResult.failure(deposit.getResult());
                }
                return ActionResult.success();
            }
            try {
                final boolean success = storage.economy().transfer(fromType, fromOwnerId, toType,
                        toOwnerId, amount, reason, actorId).join();
                return success ? ActionResult.<Void>success()
                        : ActionResult.<Void>failure(OperationResult.INSUFFICIENT_FUNDS);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not transfer money", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<List<Transaction>> history(final AccountType type, final String ownerId,
                                                        final int limit) {
        return CompletableFuture.supplyAsync(() -> {
            if (type == AccountType.PLAYER && provider != null) {
                return Collections.emptyList();
            }
            try {
                return storage.economy().history(type, ownerId, limit).join();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not read transaction history", exception.getCause());
                return Collections.emptyList();
            }
        }, executor);
    }

    public Money toMoney(final BigDecimal amount) {
        return Money.of(amount, settings.getCurrency());
    }

    private Transaction synthetic(final AccountType type, final String ownerId, final Money amount,
                                  final Money balance, final String reason, final UUID actorId) {
        return new Transaction(UUID.randomUUID(), type, ownerId, amount, balance, reason, actorId,
                Instant.now());
    }

    private void publish(final Transaction transaction) {
        events.publish(new EconomyTransactionEvent(transaction.getId(),
                transaction.getAccountType(), transaction.getOwnerId(),
                transaction.getAmount(), transaction.getActorId()));
    }
}

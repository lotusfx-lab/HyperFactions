package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.EconomyAccount;
import me.lotusfx.hyperfactions.api.model.Money;
import me.lotusfx.hyperfactions.api.model.Transaction;
import me.lotusfx.hyperfactions.api.storage.EconomyRepository;
import me.lotusfx.hyperfactions.api.storage.StorageException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Transactional JDBC ledger. Balance changes and their ledger rows are always committed
 * together; SQLite computes in Java because balances are stored as exact text there.
 */
final class JdbcEconomyRepository extends AbstractJdbcRepository implements EconomyRepository {
    private static final String ACCOUNT_COLUMNS =
            "account_type, owner_id, balance, currency, version";
    private static final String TRANSACTION_COLUMNS =
            "id, account_type, owner_id, amount, balance_after, currency, reason, actor_id, created_at";

    private final String accounts;
    private final String transactions;

    JdbcEconomyRepository(final Database database) {
        super(database);
        this.accounts = table("economy_accounts");
        this.transactions = table("transactions");
    }

    @Override
    public CompletableFuture<EconomyAccount> getOrCreate(final AccountType type,
                                                         final String ownerId,
                                                         final Money initial) {
        if (initial.isNegative()) {
            throw new IllegalArgumentException("initial balance must not be negative");
        }
        return async("get or create economy account", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO " + accounts
                            + " (account_type, owner_id, balance, currency, version) "
                            + "VALUES (?, ?, ?, ?, 0)")) {
                statement.setString(1, type.name());
                statement.setString(2, ownerId);
                SqlSupport.setMoney(statement, 3, initial.getAmount(), dialect());
                statement.setString(4, initial.getCurrency());
                statement.executeUpdate();
            } catch (final SQLException exception) {
                if (!SqlDialect.isDuplicateKey(exception)) {
                    throw exception;
                }
            }
            final EconomyAccount account = selectAccount(connection, false, type, ownerId);
            if (account == null) {
                throw new StorageException("economy account disappeared after creation");
            }
            return account;
        });
    }

    @Override
    public CompletableFuture<Optional<EconomyAccount>> find(final AccountType type,
                                                           final String ownerId) {
        return async("find economy account", connection -> Optional.ofNullable(
                selectAccount(connection, false, type, ownerId)));
    }

    @Override
    public CompletableFuture<Transaction> deposit(final AccountType type, final String ownerId,
                                                  final Money amount, final String reason,
                                                  final UUID actorId) {
        requirePositive(amount);
        return async("deposit", connection -> inTransaction(connection,
                new TransactionWork<Transaction>() {
                @Override
                public Transaction run() throws SQLException {
                    ensureAccount(connection, type, ownerId, amount.getCurrency());
                    final EconomyAccount account = requireAccount(connection, true, type, ownerId);
                    requireCurrency(account, amount.getCurrency());
                    final Money balanceAfter = account.getBalance().add(amount);
                    updateBalance(connection, type, ownerId, balanceAfter);
                    final Transaction transaction = new Transaction(UUID.randomUUID(), type,
                            ownerId, amount, balanceAfter, reason, actorId, Instant.now());
                    insertTransaction(connection, transaction);
                    return transaction;
                }
            }));
    }

    @Override
    public CompletableFuture<Optional<Transaction>> withdraw(final AccountType type,
                                                            final String ownerId,
                                                            final Money amount,
                                                            final String reason,
                                                            final UUID actorId) {
        requirePositive(amount);
        return async("withdraw", connection -> inTransaction(connection,
                new TransactionWork<Optional<Transaction>>() {
                    @Override
                    public Optional<Transaction> run() throws SQLException {
                        final EconomyAccount account = selectAccount(connection, true, type, ownerId);
                        if (account == null
                                || account.getBalance().compareTo(amount) < 0) {
                            return Optional.empty();
                        }
                        requireCurrency(account, amount.getCurrency());
                        final Money balanceAfter = account.getBalance().subtract(amount);
                        updateBalance(connection, type, ownerId, balanceAfter);
                        final Transaction transaction = new Transaction(UUID.randomUUID(), type,
                                ownerId, amount.negate(), balanceAfter, reason, actorId,
                                Instant.now());
                        insertTransaction(connection, transaction);
                        return Optional.of(transaction);
                    }
                }));
    }

    @Override
    public CompletableFuture<Boolean> transfer(final AccountType fromType,
                                               final String fromOwnerId,
                                               final AccountType toType,
                                               final String toOwnerId,
                                               final Money amount,
                                               final String reason,
                                               final UUID actorId) {
        requirePositive(amount);
        if (fromType == toType && fromOwnerId.equals(toOwnerId)) {
            return async("transfer to self", connection -> Boolean.TRUE);
        }
        return async("transfer", connection -> inTransaction(connection,
                new TransactionWork<Boolean>() {
                @Override
                public Boolean run() throws SQLException {
                    ensureAccount(connection, fromType, fromOwnerId, amount.getCurrency());
                    ensureAccount(connection, toType, toOwnerId, amount.getCurrency());
                    final String firstKey = fromType.name() + ':' + fromOwnerId;
                    final String secondKey = toType.name() + ':' + toOwnerId;
                    final EconomyAccount source;
                    final EconomyAccount target;
                    if (firstKey.compareTo(secondKey) <= 0) {
                        source = requireAccount(connection, true, fromType, fromOwnerId);
                        target = requireAccount(connection, true, toType, toOwnerId);
                    } else {
                        target = requireAccount(connection, true, toType, toOwnerId);
                        source = requireAccount(connection, true, fromType, fromOwnerId);
                    }
                    requireCurrency(source, amount.getCurrency());
                    requireCurrency(target, amount.getCurrency());
                    if (source.getBalance().compareTo(amount) < 0) {
                        return Boolean.FALSE;
                    }
                    final Money sourceAfter = source.getBalance().subtract(amount);
                    final Money targetAfter = target.getBalance().add(amount);
                    updateBalance(connection, fromType, fromOwnerId, sourceAfter);
                    updateBalance(connection, toType, toOwnerId, targetAfter);
                    final Instant now = Instant.now();
                    insertTransaction(connection, new Transaction(UUID.randomUUID(), fromType,
                            fromOwnerId, amount.negate(), sourceAfter, reason, actorId, now));
                    insertTransaction(connection, new Transaction(UUID.randomUUID(), toType,
                            toOwnerId, amount, targetAfter, reason, actorId, now));
                    return Boolean.TRUE;
                }
            }));
    }

    @Override
    public CompletableFuture<List<Transaction>> history(final AccountType type,
                                                        final String ownerId, final int limit) {
        return async("economy history", connection -> {
            final List<Transaction> history = new ArrayList<Transaction>();
            if (limit <= 0) {
                return history;
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT " + TRANSACTION_COLUMNS + " FROM " + transactions
                            + " WHERE account_type=? AND owner_id=?"
                            + " ORDER BY created_at DESC, id DESC" + dialect().limitClause())) {
                statement.setString(1, type.name());
                statement.setString(2, ownerId);
                statement.setInt(3, limit);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        history.add(readTransaction(resultSet));
                    }
                }
            }
            return history;
        });
    }

    @Override
    public CompletableFuture<Money> total(final AccountType type, final String currency) {
        return async("economy total", connection -> {
            if (dialect() == SqlDialect.SQLITE) {
                BigDecimal total = BigDecimal.ZERO;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT balance FROM " + accounts
                                + " WHERE account_type=? AND currency=?")) {
                    statement.setString(1, type.name());
                    statement.setString(2, currency);
                    try (ResultSet resultSet = statement.executeQuery()) {
                        while (resultSet.next()) {
                            total = total.add(SqlSupport.getMoney(resultSet, "balance", dialect()));
                        }
                    }
                }
                return Money.of(total, currency);
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COALESCE(SUM(balance), 0) AS total FROM " + accounts
                            + " WHERE account_type=? AND currency=?")) {
                statement.setString(1, type.name());
                statement.setString(2, currency);
                try (ResultSet resultSet = statement.executeQuery()) {
                    final BigDecimal total = resultSet.next()
                            ? SqlSupport.getMoney(resultSet, "total", dialect()) : BigDecimal.ZERO;
                    return Money.of(total, currency);
                }
            }
        });
    }

    @Override
    public CompletableFuture<Long> count() {
        return async("count economy accounts", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM " + accounts);
                 ResultSet resultSet = statement.executeQuery()) {
                return Long.valueOf(resultSet.next() ? resultSet.getLong(1) : 0L);
            }
        });
    }

    private EconomyAccount selectAccount(final Connection connection, final boolean forUpdate,
                                         final AccountType type, final String ownerId)
            throws SQLException {
        final String sql = "SELECT " + ACCOUNT_COLUMNS + " FROM " + accounts
                + " WHERE account_type=? AND owner_id=?"
                + (forUpdate ? dialect().forUpdateClause() : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, type.name());
            statement.setString(2, ownerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                final String currency = resultSet.getString("currency");
                return new EconomyAccount(type, ownerId,
                        Money.of(SqlSupport.getMoney(resultSet, "balance", dialect()), currency),
                        resultSet.getLong("version"));
            }
        }
    }

    private EconomyAccount requireAccount(final Connection connection, final boolean forUpdate,
                                          final AccountType type, final String ownerId)
            throws SQLException {
        final EconomyAccount account = selectAccount(connection, forUpdate, type, ownerId);
        if (account == null) {
            throw new StorageException("missing economy account " + type + ':' + ownerId);
        }
        return account;
    }

    private void ensureAccount(final Connection connection, final AccountType type,
                               final String ownerId, final String currency) throws SQLException {
        final java.sql.Savepoint savepoint = connection.setSavepoint();
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO " + accounts
                        + " (account_type, owner_id, balance, currency, version) "
                        + "VALUES (?, ?, ?, ?, 0)")) {
            statement.setString(1, type.name());
            statement.setString(2, ownerId);
            SqlSupport.setMoney(statement, 3, BigDecimal.ZERO, dialect());
            statement.setString(4, currency);
            statement.executeUpdate();
        } catch (final SQLException exception) {
            if (!SqlDialect.isDuplicateKey(exception)) {
                throw exception;
            }
            // Recover the transaction on databases that abort after a constraint error.
            connection.rollback(savepoint);
        }
    }

    private void updateBalance(final Connection connection, final AccountType type,
                               final String ownerId, final Money balance) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE " + accounts
                        + " SET balance=?, version=version+1 WHERE account_type=? AND owner_id=?")) {
            SqlSupport.setMoney(statement, 1, balance.getAmount(), dialect());
            statement.setString(2, type.name());
            statement.setString(3, ownerId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("economy account update lost its row: "
                        + type + ':' + ownerId);
            }
        }
    }

    private void insertTransaction(final Connection connection, final Transaction transaction)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO " + transactions + " (" + TRANSACTION_COLUMNS
                        + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            SqlSupport.setUuid(statement, 1, transaction.getId());
            statement.setString(2, transaction.getAccountType().name());
            statement.setString(3, transaction.getOwnerId());
            SqlSupport.setMoney(statement, 4, transaction.getAmount().getAmount(), dialect());
            SqlSupport.setMoney(statement, 5, transaction.getBalanceAfter().getAmount(), dialect());
            statement.setString(6, transaction.getBalanceAfter().getCurrency());
            statement.setString(7, transaction.getReason());
            SqlSupport.setUuid(statement, 8, transaction.getActorId());
            SqlSupport.setInstant(statement, 9, transaction.getCreatedAt());
            statement.executeUpdate();
        }
    }

    private Transaction readTransaction(final ResultSet resultSet) throws SQLException {
        final String currency = resultSet.getString("currency");
        return new Transaction(
                SqlSupport.getUuid(resultSet, "id"),
                SqlSupport.enumValue(AccountType.class,
                        resultSet.getString("account_type"), AccountType.SERVER),
                resultSet.getString("owner_id"),
                Money.of(SqlSupport.getMoney(resultSet, "amount", dialect()), currency),
                Money.of(SqlSupport.getMoney(resultSet, "balance_after", dialect()), currency),
                SqlSupport.getString(resultSet, "reason"),
                SqlSupport.getUuid(resultSet, "actor_id"),
                SqlSupport.getInstant(resultSet, "created_at"));
    }

    private <T> T inTransaction(final Connection connection, final TransactionWork<T> work)
            throws SQLException {
        final boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try {
            final T result = work.run();
            connection.commit();
            return result;
        } catch (final SQLException exception) {
            rollback(connection);
            throw exception;
        } catch (final RuntimeException exception) {
            rollback(connection);
            throw exception;
        } finally {
            connection.setAutoCommit(autoCommit);
        }
    }

    private static void rollback(final Connection connection) {
        try {
            connection.rollback();
        } catch (final SQLException ignored) {
            // Preserve the original failure.
        }
    }

    private static void requirePositive(final Money amount) {
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("amount must be positive");
        }
    }

    private static void requireCurrency(final EconomyAccount account, final String currency) {
        if (!account.getBalance().getCurrency().equals(currency)) {
            throw new StorageException("currency mismatch for account " + account.getType()
                    + ':' + account.getOwnerId() + " (" + account.getBalance().getCurrency()
                    + " != " + currency + ')');
        }
    }

    /**
     * Unit of work executed inside a single database transaction.
     */
    private interface TransactionWork<T> {
        T run() throws SQLException;
    }
}

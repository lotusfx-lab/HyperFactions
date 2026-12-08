package me.lotusfx.hyperfactions.storage;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import me.lotusfx.hyperfactions.api.storage.StorageException;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Owns the Hikari pool, dialect and table prefix and runs repository work on the supplied
 * executor with one connection per operation.
 */
final class Database {
    private final SqlStorageConfig config;
    private final SqlDialect dialect;
    private final Executor executor;
    private final Logger logger;
    private final String tablePrefix;
    private final AtomicReference<HikariDataSource> dataSource =
            new AtomicReference<HikariDataSource>();

    Database(final SqlStorageConfig config, final Executor executor, final Logger logger) {
        this.config = config;
        this.dialect = SqlDialect.of(config.getType());
        this.executor = executor;
        this.logger = logger;
        this.tablePrefix = "hf_" + config.getTablePrefix();
    }

    SqlDialect dialect() {
        return dialect;
    }

    String tablePrefix() {
        return tablePrefix;
    }

    String table(final String logicalName) {
        return dialect.quote(tablePrefix + logicalName);
    }

    HikariDataSource dataSource() {
        final HikariDataSource current = dataSource.get();
        if (current == null || current.isClosed()) {
            throw new StorageException("storage is not initialized");
        }
        return current;
    }

    void initialize() {
        final HikariConfig hikari = new HikariConfig();
        hikari.setPoolName("HyperFactions-" + config.getType().name().toLowerCase(java.util.Locale.ROOT));
        hikari.setJdbcUrl(dialect.jdbcUrl(config));
        hikari.setDriverClassName(dialect.driverClassName());
        hikari.setMaximumPoolSize(config.getPoolSize());
        hikari.setMinimumIdle(Math.min(1, config.getPoolSize()));
        hikari.setConnectionTimeout(config.getConnectionTimeoutMs());
        if (!config.getUsername().isEmpty()) {
            hikari.setUsername(config.getUsername());
        } else if (config.getType() == me.lotusfx.hyperfactions.api.storage.StorageType.H2) {
            hikari.setUsername("sa");
        }
        if (!config.getPassword().isEmpty()) {
            hikari.setPassword(config.getPassword());
        }
        if (config.getType() == me.lotusfx.hyperfactions.api.storage.StorageType.SQLITE) {
            hikari.setConnectionInitSql("PRAGMA busy_timeout = 10000");
        }
        final HikariDataSource created = new HikariDataSource(hikari);
        dataSource.set(created);
        try {
            Migrations.apply(this);
        } catch (final RuntimeException exception) {
            created.close();
            dataSource.compareAndSet(created, null);
            throw exception;
        }
    }

    void close() {
        final HikariDataSource current = dataSource.getAndSet(null);
        if (current != null) {
            current.close();
        }
    }

    <T> CompletableFuture<T> async(final String action, final SqlWork<T> work) {
        final CompletableFuture<T> future = new CompletableFuture<T>();
        try {
            executor.execute(new Runnable() {
                @Override
                public void run() {
                    try (Connection connection = dataSource().getConnection()) {
                        future.complete(work.run(connection));
                    } catch (final SQLException exception) {
                        logger.log(Level.FINE, action + " failed", exception);
                        future.completeExceptionally(new StorageException(
                                action + " failed: " + exception.getMessage(), exception));
                    } catch (final StorageException exception) {
                        future.completeExceptionally(exception);
                    } catch (final RuntimeException exception) {
                        logger.log(Level.WARNING, action + " failed", exception);
                        future.completeExceptionally(exception);
                    } catch (final Throwable throwable) {
                        future.completeExceptionally(new StorageException(
                                action + " failed: " + throwable.getMessage(), throwable));
                    }
                }
            });
        } catch (final RejectedExecutionException exception) {
            future.completeExceptionally(new StorageException(
                    "storage executor rejected " + action, exception));
        }
        return future;
    }

    /**
     * Work executed with one borrowed connection.
     */
    interface SqlWork<T> {
        T run(Connection connection) throws SQLException;
    }
}

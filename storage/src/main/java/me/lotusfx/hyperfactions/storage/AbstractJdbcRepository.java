package me.lotusfx.hyperfactions.storage;

import java.util.concurrent.CompletableFuture;

/**
 * Common access to the database and executor for JDBC repositories.
 */
abstract class AbstractJdbcRepository {
    protected final Database database;

    AbstractJdbcRepository(final Database database) {
        this.database = database;
    }

    protected final SqlDialect dialect() {
        return database.dialect();
    }

    protected final String table(final String name) {
        return database.table(name);
    }

    protected final <T> CompletableFuture<T> async(final String action,
                                                   final Database.SqlWork<T> work) {
        return database.async(action, work);
    }
}

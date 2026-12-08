package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.storage.StorageType;

import java.util.regex.Pattern;

/**
 * Immutable connection settings for {@link SqlStorage}. Use {@link #builder()} to build a
 * configuration; defaults target a local SQLite database.
 */
public final class SqlStorageConfig {
    private static final Pattern TABLE_PREFIX = Pattern.compile("[A-Za-z0-9_]*");

    private final StorageType type;
    private final String sqliteFile;
    private final String host;
    private final int port;
    private final String database;
    private final String username;
    private final String password;
    private final String tablePrefix;
    private final int poolSize;
    private final long connectionTimeoutMs;
    private final boolean ssl;

    private SqlStorageConfig(final Builder builder) {
        if (builder.type == null) {
            throw new IllegalArgumentException("storage type is required");
        }
        this.type = builder.type;
        this.sqliteFile = requireText(builder.sqliteFile, "sqliteFile");
        this.host = requireText(builder.host, "host");
        this.database = requireText(builder.database, "database");
        this.username = builder.username == null ? "" : builder.username;
        this.password = builder.password == null ? "" : builder.password;
        this.tablePrefix = builder.tablePrefix == null ? "" : builder.tablePrefix;
        if (!TABLE_PREFIX.matcher(this.tablePrefix).matches()) {
            throw new IllegalArgumentException(
                    "table prefix may only contain letters, digits and underscores");
        }
        if (this.tablePrefix.length() > 32) {
            throw new IllegalArgumentException("table prefix must not exceed 32 characters");
        }
        if (builder.poolSize < 1) {
            throw new IllegalArgumentException("pool size must be at least 1");
        }
        if (builder.connectionTimeoutMs < 1L) {
            throw new IllegalArgumentException("connection timeout must be positive");
        }
        this.poolSize = builder.poolSize;
        this.connectionTimeoutMs = builder.connectionTimeoutMs;
        this.ssl = builder.ssl;
        final int resolvedPort = builder.port > 0 ? builder.port : defaultPort(builder.type);
        if (resolvedPort < 0 || resolvedPort > 65535) {
            throw new IllegalArgumentException("invalid port: " + resolvedPort);
        }
        this.port = resolvedPort;
    }

    private static String requireText(final String value, final String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(name + " must not be empty");
        }
        return value.trim();
    }

    private static int defaultPort(final StorageType type) {
        switch (type) {
            case MYSQL:
                return 3306;
            case POSTGRESQL:
                return 5432;
            default:
                return 0;
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(final StorageType type) {
        return new Builder().type(type);
    }

    public StorageType getType() {
        return type;
    }

    /** File name or path used by the SQLite driver. */
    public String getSqliteFile() {
        return sqliteFile;
    }

    /** Alias for {@link #getSqliteFile()}. */
    public String getSqlitePath() {
        return sqliteFile;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getDatabase() {
        return database;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    /** Extra prefix inserted after the mandatory {@code hf_} prefix. */
    public String getTablePrefix() {
        return tablePrefix;
    }

    public int getPoolSize() {
        return poolSize;
    }

    public long getConnectionTimeoutMs() {
        return connectionTimeoutMs;
    }

    public boolean isSsl() {
        return ssl;
    }

    public boolean isSslEnabled() {
        return ssl;
    }

    /**
     * Mutable builder for {@link SqlStorageConfig}.
     */
    public static final class Builder {
        private StorageType type = StorageType.SQLITE;
        private String sqliteFile = "hyperfactions.db";
        private String host = "localhost";
        private int port = -1;
        private String database = "hyperfactions";
        private String username = "";
        private String password = "";
        private String tablePrefix = "";
        private int poolSize = 8;
        private long connectionTimeoutMs = 10000L;
        private boolean ssl;

        public Builder type(final StorageType value) {
            this.type = value;
            return this;
        }

        public Builder sqliteFile(final String value) {
            this.sqliteFile = value;
            return this;
        }

        public Builder host(final String value) {
            this.host = value;
            return this;
        }

        public Builder port(final int value) {
            this.port = value;
            return this;
        }

        public Builder database(final String value) {
            this.database = value;
            return this;
        }

        public Builder username(final String value) {
            this.username = value;
            return this;
        }

        public Builder password(final String value) {
            this.password = value;
            return this;
        }

        public Builder tablePrefix(final String value) {
            this.tablePrefix = value;
            return this;
        }

        public Builder poolSize(final int value) {
            this.poolSize = value;
            return this;
        }

        public Builder connectionTimeoutMs(final long value) {
            this.connectionTimeoutMs = value;
            return this;
        }

        public Builder ssl(final boolean value) {
            this.ssl = value;
            return this;
        }

        public SqlStorageConfig build() {
            return new SqlStorageConfig(this);
        }
    }
}

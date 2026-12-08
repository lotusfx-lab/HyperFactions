package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.storage.AuditRepository;
import me.lotusfx.hyperfactions.api.storage.BanRepository;
import me.lotusfx.hyperfactions.api.storage.ChestRepository;
import me.lotusfx.hyperfactions.api.storage.ClaimRepository;
import me.lotusfx.hyperfactions.api.storage.EconomyRepository;
import me.lotusfx.hyperfactions.api.storage.FactionRepository;
import me.lotusfx.hyperfactions.api.storage.HomeRepository;
import me.lotusfx.hyperfactions.api.storage.InviteRepository;
import me.lotusfx.hyperfactions.api.storage.MemberRepository;
import me.lotusfx.hyperfactions.api.storage.PlayerSettingsRepository;
import me.lotusfx.hyperfactions.api.storage.QuestProgressRepository;
import me.lotusfx.hyperfactions.api.storage.RelationRepository;
import me.lotusfx.hyperfactions.api.storage.SiegeRepository;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.api.storage.StorageException;
import me.lotusfx.hyperfactions.api.storage.StorageType;
import me.lotusfx.hyperfactions.api.storage.UpgradeRepository;
import me.lotusfx.hyperfactions.api.storage.WarRepository;
import me.lotusfx.hyperfactions.api.storage.WarpRepository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * JDBC implementation of the storage facade. All repository calls run on the supplied
 * executor; one pool connection is borrowed per operation.
 */
public final class SqlStorage implements Storage {
    private final SqlStorageConfig config;
    private final Executor executor;
    private final Logger logger;
    private final Database database;
    private final AtomicBoolean initialized = new AtomicBoolean();
    private final Object healthLock = new Object();

    private final FactionRepository factions;
    private final MemberRepository members;
    private final ClaimRepository claims;
    private final RelationRepository relations;
    private final InviteRepository invites;
    private final WarpRepository warps;
    private final HomeRepository homes;
    private final BanRepository bans;
    private final QuestProgressRepository questProgress;
    private final UpgradeRepository upgrades;
    private final WarRepository wars;
    private final SiegeRepository sieges;
    private final EconomyRepository economy;
    private final PlayerSettingsRepository playerSettings;
    private final AuditRepository audit;
    private final ChestRepository chests;

    private long lastHealthCheck;
    private boolean lastHealth;

    public SqlStorage(final SqlStorageConfig config, final Executor executor,
                      final Logger logger) {
        if (config == null) {
            throw new IllegalArgumentException("config is required");
        }
        if (executor == null) {
            throw new IllegalArgumentException("executor is required");
        }
        if (logger == null) {
            throw new IllegalArgumentException("logger is required");
        }
        this.config = config;
        this.executor = executor;
        this.logger = logger;
        this.database = new Database(config, executor, logger);
        this.factions = new JdbcFactionRepository(database);
        this.members = new JdbcMemberRepository(database);
        this.claims = new JdbcClaimRepository(database);
        this.relations = new JdbcRelationRepository(database);
        this.invites = new JdbcInviteRepository(database);
        this.warps = new JdbcWarpRepository(database);
        this.homes = new JdbcHomeRepository(database);
        this.bans = new JdbcBanRepository(database);
        this.questProgress = new JdbcQuestProgressRepository(database);
        this.upgrades = new JdbcUpgradeRepository(database);
        this.wars = new JdbcWarRepository(database);
        this.sieges = new JdbcSiegeRepository(database);
        this.economy = new JdbcEconomyRepository(database);
        this.playerSettings = new JdbcPlayerSettingsRepository(database);
        this.audit = new JdbcAuditRepository(database);
        this.chests = new JdbcChestRepository(database);
    }

    @Override
    public StorageType getType() {
        return config.getType();
    }

    @Override
    public CompletableFuture<Void> initialize() {
        final CompletableFuture<Void> result = new CompletableFuture<Void>();
        if (!initialized.compareAndSet(false, true)) {
            result.complete(null);
            return result;
        }
        try {
            executor.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        database.initialize();
                        logger.info("HyperFactions storage ready (" + config.getType()
                                + ", prefix hf_" + config.getTablePrefix() + ')');
                        result.complete(null);
                    } catch (final Throwable throwable) {
                        initialized.set(false);
                        database.close();
                        logger.log(Level.SEVERE, "HyperFactions storage initialization failed",
                                throwable);
                        result.completeExceptionally(wrap("initialize storage", throwable));
                    }
                }
            });
        } catch (final RejectedExecutionException exception) {
            initialized.set(false);
            result.completeExceptionally(new StorageException(
                    "storage executor rejected initialization", exception));
        }
        return result;
    }

    @Override
    public CompletableFuture<Void> close() {
        final CompletableFuture<Void> result = new CompletableFuture<Void>();
        try {
            executor.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        initialized.set(false);
                        database.close();
                        synchronized (healthLock) {
                            lastHealthCheck = 0L;
                            lastHealth = false;
                        }
                    } catch (final RuntimeException exception) {
                        logger.log(Level.WARNING, "Error while closing storage", exception);
                    } finally {
                        result.complete(null);
                    }
                }
            });
        } catch (final RejectedExecutionException exception) {
            initialized.set(false);
            database.close();
            result.complete(null);
        }
        return result;
    }

    @Override
    public boolean isHealthy() {
        synchronized (healthLock) {
            final long now = System.currentTimeMillis();
            if (lastHealthCheck != 0L && now - lastHealthCheck < 1000L) {
                return lastHealth;
            }
            boolean healthy = false;
            try (Connection connection = database.dataSource().getConnection();
                 PreparedStatement statement = connection.prepareStatement("SELECT 1");
                 ResultSet resultSet = statement.executeQuery()) {
                healthy = resultSet.next();
            } catch (final Exception exception) {
                logger.log(Level.FINE, "Storage health check failed", exception);
            }
            lastHealthCheck = now;
            lastHealth = healthy;
            return healthy;
        }
    }

    @Override
    public FactionRepository factions() {
        return factions;
    }

    @Override
    public MemberRepository members() {
        return members;
    }

    @Override
    public ClaimRepository claims() {
        return claims;
    }

    @Override
    public RelationRepository relations() {
        return relations;
    }

    @Override
    public InviteRepository invites() {
        return invites;
    }

    @Override
    public WarpRepository warps() {
        return warps;
    }

    @Override
    public HomeRepository homes() {
        return homes;
    }

    @Override
    public BanRepository bans() {
        return bans;
    }

    @Override
    public QuestProgressRepository questProgress() {
        return questProgress;
    }

    @Override
    public UpgradeRepository upgrades() {
        return upgrades;
    }

    @Override
    public WarRepository wars() {
        return wars;
    }

    @Override
    public SiegeRepository sieges() {
        return sieges;
    }

    @Override
    public EconomyRepository economy() {
        return economy;
    }

    @Override
    public PlayerSettingsRepository playerSettings() {
        return playerSettings;
    }

    @Override
    public AuditRepository audit() {
        return audit;
    }

    @Override
    public ChestRepository chests() {
        return chests;
    }

    private static StorageException wrap(final String action, final Throwable throwable) {
        if (throwable instanceof StorageException) {
            return (StorageException) throwable;
        }
        return new StorageException(action + " failed: " + throwable.getMessage(), throwable);
    }
}

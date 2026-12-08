package me.lotusfx.hyperfactions.api.storage;

import java.util.concurrent.CompletableFuture;

/**
 * Aggregated storage facade. The platform bootstrap constructs one implementation and
 * injects it into the core.
 */
public interface Storage {
    StorageType getType();

    CompletableFuture<Void> initialize();

    CompletableFuture<Void> close();

    boolean isHealthy();

    FactionRepository factions();

    MemberRepository members();

    ClaimRepository claims();

    RelationRepository relations();

    InviteRepository invites();

    WarpRepository warps();

    HomeRepository homes();

    BanRepository bans();

    QuestProgressRepository questProgress();

    UpgradeRepository upgrades();

    WarRepository wars();

    SiegeRepository sieges();

    EconomyRepository economy();

    PlayerSettingsRepository playerSettings();

    AuditRepository audit();

    ChestRepository chests();
}

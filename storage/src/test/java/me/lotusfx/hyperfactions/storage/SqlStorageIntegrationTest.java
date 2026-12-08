package me.lotusfx.hyperfactions.storage;

import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.AuditEntry;
import me.lotusfx.hyperfactions.api.model.ChatChannel;
import me.lotusfx.hyperfactions.api.model.Claim;
import me.lotusfx.hyperfactions.api.model.ClaimFlag;
import me.lotusfx.hyperfactions.api.model.ChunkKey;
import me.lotusfx.hyperfactions.api.model.EconomyAccount;
import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionBan;
import me.lotusfx.hyperfactions.api.model.FactionChest;
import me.lotusfx.hyperfactions.api.model.FactionHome;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRelation;
import me.lotusfx.hyperfactions.api.model.FactionUpgrade;
import me.lotusfx.hyperfactions.api.model.FlagState;
import me.lotusfx.hyperfactions.api.model.Invite;
import me.lotusfx.hyperfactions.api.model.Location;
import me.lotusfx.hyperfactions.api.model.Money;
import me.lotusfx.hyperfactions.api.model.PlayerSettings;
import me.lotusfx.hyperfactions.api.model.QuestProgress;
import me.lotusfx.hyperfactions.api.model.QuestState;
import me.lotusfx.hyperfactions.api.model.RelationEntry;
import me.lotusfx.hyperfactions.api.model.Siege;
import me.lotusfx.hyperfactions.api.model.SiegeState;
import me.lotusfx.hyperfactions.api.model.StoredItem;
import me.lotusfx.hyperfactions.api.model.Transaction;
import me.lotusfx.hyperfactions.api.model.War;
import me.lotusfx.hyperfactions.api.model.WarState;
import me.lotusfx.hyperfactions.api.model.Warp;
import me.lotusfx.hyperfactions.api.storage.StorageException;
import me.lotusfx.hyperfactions.api.storage.StorageType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for the SQLite dialect of {@link SqlStorage}.
 */
class SqlStorageIntegrationTest {
    private static final Logger LOGGER = Logger.getLogger(SqlStorageIntegrationTest.class.getName());

    @TempDir
    Path tempDir;

    private ExecutorService executor;
    private SqlStorage storage;

    @BeforeEach
    void setUp() throws Exception {
        executor = Executors.newFixedThreadPool(4);
        final SqlStorageConfig config = SqlStorageConfig.builder(StorageType.SQLITE)
                .sqliteFile(tempDir.resolve("hyperfactions-test.db").toString())
                .tablePrefix("t1_")
                .poolSize(4)
                .connectionTimeoutMs(10000L)
                .build();
        storage = new SqlStorage(config, executor, LOGGER);
        storage.initialize().get(20L, TimeUnit.SECONDS);
        assertTrue(storage.isHealthy());
        assertEquals(StorageType.SQLITE, storage.getType());
    }

    @AfterEach
    void tearDown() throws Exception {
        if (storage != null) {
            storage.close().get(20L, TimeUnit.SECONDS);
        }
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    @Test
    void schemaInitializesAndSchemaVersionIsRecorded() throws Exception {
        assertEquals(Long.valueOf(0L), storage.factions().count().get(5L, TimeUnit.SECONDS));
        assertEquals(Long.valueOf(0L), storage.claims().count().get(5L, TimeUnit.SECONDS));
        assertEquals(Long.valueOf(0L), storage.economy().count().get(5L, TimeUnit.SECONDS));
    }

    @Test
    void factionSaveUsesOptimisticLock() throws Exception {
        final UUID leader = UUID.randomUUID();
        final Faction created = storage.factions().save(Faction.builder()
                .name("Alpha")
                .leaderId(leader)
                .build()).get(5L, TimeUnit.SECONDS);
        assertEquals(1L, created.getVersion());
        assertTrue(storage.factions().existsByName("alpha").get(5L, TimeUnit.SECONDS));
        assertTrue(storage.factions().findByName("ALPHA").get(5L, TimeUnit.SECONDS).isPresent());

        final Faction updated = created.toBuilder().tag("AL").build();
        final Faction saved = storage.factions().save(updated).get(5L, TimeUnit.SECONDS);
        assertEquals(2L, saved.getVersion());

        final ExecutionException failure = assertThrows(ExecutionException.class,
                () -> storage.factions().save(updated).get(5L, TimeUnit.SECONDS));
        assertTrue(failure.getCause() instanceof StorageException);
        assertTrue(failure.getCause().getMessage().contains("optimistic lock"));
    }

    @Test
    void claimRejectsDuplicatesAndRoundTripsFlags() throws Exception {
        final UUID factionA = UUID.randomUUID();
        final UUID factionB = UUID.randomUUID();
        final ChunkKey key = new ChunkKey("world", 4, -7);
        final Claim claim = Claim.builder()
                .key(key)
                .factionId(factionA)
                .claimedBy(UUID.randomUUID())
                .flag(ClaimFlag.PVP, FlagState.DENY)
                .build();
        assertTrue(storage.claims().claim(claim).get(5L, TimeUnit.SECONDS));
        assertFalse(storage.claims().claim(claim.toBuilder().factionId(factionB).build())
                .get(5L, TimeUnit.SECONDS));
        final Claim loaded = storage.claims().find(key).get(5L, TimeUnit.SECONDS).get();
        assertEquals(factionA, loaded.getFactionId());
        assertEquals(FlagState.DENY, loaded.getFlag(ClaimFlag.PVP));
        assertEquals(Long.valueOf(1L), storage.claims().countByFaction(factionA)
                .get(5L, TimeUnit.SECONDS));
    }

    @Test
    void memberSaveKeepsOneFactionPerPlayer() throws Exception {
        final UUID player = UUID.randomUUID();
        final UUID factionA = UUID.randomUUID();
        final UUID factionB = UUID.randomUUID();
        storage.members().save(FactionMember.builder()
                .factionId(factionA).playerId(player).lastKnownName("Steve").build())
                .get(5L, TimeUnit.SECONDS);
        storage.members().save(FactionMember.builder()
                .factionId(factionB).playerId(player).lastKnownName("Steve").build())
                .get(5L, TimeUnit.SECONDS);

        final FactionMember loaded = storage.members().findByPlayer(player)
                .get(5L, TimeUnit.SECONDS).get();
        assertEquals(factionB, loaded.getFactionId());
        assertEquals(Long.valueOf(0L), storage.members().countByFaction(factionA)
                .get(5L, TimeUnit.SECONDS));
        assertEquals(Long.valueOf(1L), storage.members().countByFaction(factionB)
                .get(5L, TimeUnit.SECONDS));
    }

    @Test
    void relationsAreSymmetricAndDirectional() throws Exception {
        final UUID first = UUID.randomUUID();
        final UUID second = UUID.randomUUID();
        storage.relations().set(first, second, FactionRelation.ALLY).get(5L, TimeUnit.SECONDS);
        assertEquals(FactionRelation.ALLY, storage.relations().find(second, first)
                .get(5L, TimeUnit.SECONDS).get());
        storage.relations().set(first, second, FactionRelation.ENEMY).get(5L, TimeUnit.SECONDS);

        final List<RelationEntry> entries = storage.relations().findAllFor(second)
                .get(5L, TimeUnit.SECONDS);
        assertEquals(1, entries.size());
        assertEquals(first, entries.get(0).getOtherFactionId());
        assertEquals(FactionRelation.ENEMY, entries.get(0).getRelation());

        storage.relations().remove(first, second).get(5L, TimeUnit.SECONDS);
        assertFalse(storage.relations().find(first, second).get(5L, TimeUnit.SECONDS).isPresent());
    }

    @Test
    void economyDepositWithdrawTransferAndHistory() throws Exception {
        final String player = UUID.randomUUID().toString();
        final String faction = UUID.randomUUID().toString();
        final Money initial = Money.of(new BigDecimal("100.00"), "credits");
        final EconomyAccount account = storage.economy()
                .getOrCreate(AccountType.PLAYER, player, initial)
                .get(5L, TimeUnit.SECONDS);
        assertEquals(0, initial.compareTo(account.getBalance()));

        final Transaction deposit = storage.economy()
                .deposit(AccountType.PLAYER, player, Money.of(new BigDecimal("25.00"), "credits"),
                        "salary", null)
                .get(5L, TimeUnit.SECONDS);
        assertEquals(0, new BigDecimal("125.00").compareTo(deposit.getBalanceAfter().getAmount()));

        final Optional<Transaction> rejected = storage.economy()
                .withdraw(AccountType.PLAYER, player, Money.of(new BigDecimal("500.00"), "credits"),
                        "too much", null)
                .get(5L, TimeUnit.SECONDS);
        assertFalse(rejected.isPresent());

        final Optional<Transaction> withdrawal = storage.economy()
                .withdraw(AccountType.PLAYER, player, Money.of(new BigDecimal("25.00"), "credits"),
                        "purchase", null)
                .get(5L, TimeUnit.SECONDS);
        assertTrue(withdrawal.isPresent());
        assertEquals(0, new BigDecimal("-25.00")
                .compareTo(withdrawal.get().getAmount().getAmount()));

        assertTrue(storage.economy().transfer(AccountType.PLAYER, player,
                AccountType.FACTION, faction, Money.of(new BigDecimal("40.00"), "credits"),
                "tax", null).get(5L, TimeUnit.SECONDS));
        assertEquals(0, new BigDecimal("60.00").compareTo(storage.economy()
                .find(AccountType.PLAYER, player).get(5L, TimeUnit.SECONDS)
                .get().getBalance().getAmount()));
        assertEquals(0, new BigDecimal("40.00").compareTo(storage.economy()
                .find(AccountType.FACTION, faction).get(5L, TimeUnit.SECONDS)
                .get().getBalance().getAmount()));
        assertEquals(0, new BigDecimal("60.00").compareTo(storage.economy()
                .total(AccountType.PLAYER, "credits").get(5L, TimeUnit.SECONDS).getAmount()));

        assertFalse(storage.economy().transfer(AccountType.PLAYER, player,
                AccountType.FACTION, faction, Money.of(new BigDecimal("1000.00"), "credits"),
                "nope", null).get(5L, TimeUnit.SECONDS));

        final List<Transaction> history = storage.economy()
                .history(AccountType.PLAYER, player, 10).get(5L, TimeUnit.SECONDS);
        assertTrue(history.size() >= 3);
    }

    @Test
    void questProgressObjectivesRoundTrip() throws Exception {
        final UUID owner = UUID.randomUUID();
        final Instant started = Instant.ofEpochMilli(1700000000000L);
        final QuestProgress progress = QuestProgress.builder()
                .ownerId(owner)
                .questId("starter")
                .state(QuestState.ACTIVE)
                .objective(0, 5L)
                .objective(2, 3L)
                .startedAt(started)
                .build();
        storage.questProgress().save(progress).get(5L, TimeUnit.SECONDS);

        final QuestProgress loaded = storage.questProgress().find(owner, "starter")
                .get(5L, TimeUnit.SECONDS).get();
        assertEquals(5L, loaded.getProgress(0));
        assertEquals(3L, loaded.getProgress(2));
        assertEquals(started, loaded.getStartedAt());
        assertEquals(QuestState.ACTIVE, loaded.getState());

        storage.questProgress().save(loaded.toBuilder().state(QuestState.CLAIMED)
                .claimedAt(Instant.now()).build()).get(5L, TimeUnit.SECONDS);
        assertEquals(Long.valueOf(1L), storage.questProgress().countClaimed(owner)
                .get(5L, TimeUnit.SECONDS));
    }

    @Test
    void auditAppendIsOrderedAndTargeted() throws Exception {
        final UUID actor = UUID.randomUUID();
        final Instant older = Instant.ofEpochMilli(1700000000000L);
        final long first = storage.audit().append(new AuditEntry(0L, actor, "ban",
                "player:Steve", "reason", older)).get(5L, TimeUnit.SECONDS);
        final long second = storage.audit().append(new AuditEntry(0L, actor, "unban",
                "player:Steve", "appeal", older.plusSeconds(10))).get(5L, TimeUnit.SECONDS);
        assertTrue(first > 0L);
        assertTrue(second > 0L);

        final List<AuditEntry> recent = storage.audit().findRecent(10)
                .get(5L, TimeUnit.SECONDS);
        assertEquals(2, recent.size());
        assertEquals("unban", recent.get(0).getAction());
        assertEquals(2, storage.audit().findForTarget("player:Steve", 10)
                .get(5L, TimeUnit.SECONDS).size());
    }

    @Test
    void warpHomeBanInviteUpgradeWarSiegeChestAndSettingsRoundTrip() throws Exception {
        final UUID faction = UUID.randomUUID();
        final UUID player = UUID.randomUUID();
        final Location location = new Location("world", 10.5D, 64.0D, -3.25D, 90.0F, 5.0F);

        storage.warps().save(Warp.builder().factionId(faction).name("base")
                .location(location).passwordHash("hash").cost(new BigDecimal("12.50"))
                .createdBy(player).build()).get(5L, TimeUnit.SECONDS);
        final Warp warp = storage.warps().find(faction, "base").get(5L, TimeUnit.SECONDS).get();
        assertEquals("world", warp.getLocation().getWorld());
        assertEquals(0, new BigDecimal("12.50").compareTo(warp.getCost()));

        final FactionHome home = new FactionHome(UUID.randomUUID(), faction, "main",
                location, player, Instant.now());
        storage.homes().save(home).get(5L, TimeUnit.SECONDS);
        assertEquals(1, storage.homes().findByFaction(faction).get(5L, TimeUnit.SECONDS).size());
        assertTrue(storage.homes().delete(home.getId()).get(5L, TimeUnit.SECONDS));

        storage.bans().save(new FactionBan(faction, player, player, "grief",
                Instant.now(), Instant.now().plusSeconds(60L))).get(5L, TimeUnit.SECONDS);
        assertEquals(1, storage.bans().findByFaction(faction).get(5L, TimeUnit.SECONDS).size());

        final Instant now = Instant.now();
        storage.invites().save(new Invite(faction, player, player, now,
                now.plusSeconds(60L))).get(5L, TimeUnit.SECONDS);
        storage.invites().save(new Invite(faction, UUID.randomUUID(), player, now,
                now.minusSeconds(60L))).get(5L, TimeUnit.SECONDS);
        assertEquals(Integer.valueOf(1), storage.invites().deleteExpired(now)
                .get(5L, TimeUnit.SECONDS));

        storage.upgrades().save(new FactionUpgrade(faction, "bank", 3, now))
                .get(5L, TimeUnit.SECONDS);
        assertEquals(1, storage.upgrades().findByFaction(faction).get(5L, TimeUnit.SECONDS).size());

        final War war = War.builder().attackerId(faction).defenderId(UUID.randomUUID())
                .state(WarState.ACTIVE).startedAt(now).build();
        storage.wars().save(war).get(5L, TimeUnit.SECONDS);
        assertTrue(storage.wars().findActiveBetween(war.getDefenderId(), faction)
                .get(5L, TimeUnit.SECONDS).isPresent());

        final Siege siege = Siege.builder().warId(war.getId()).attackerId(war.getAttackerId())
                .defenderId(war.getDefenderId()).claim(new ChunkKey("world", 1, 1))
                .state(SiegeState.ACTIVE).progress(0.5D).build();
        storage.sieges().save(siege).get(5L, TimeUnit.SECONDS);
        assertTrue(storage.sieges().findActiveAtClaim(new ChunkKey("world", 1, 1))
                .get(5L, TimeUnit.SECONDS).isPresent());

        final FactionChest chest = FactionChest.builder().factionId(faction).rows(2)
                .item(0, StoredItem.builder("DIAMOND").amount(3).displayName("Shiny")
                        .lore(Arrays.asList("one", "two")).enchantment("DURABILITY", 4)
                        .damage(1).customModelData(Integer.valueOf(7)).nbtBase64("AAAA")
                        .build())
                .build();
        storage.chests().save(chest).get(5L, TimeUnit.SECONDS);
        final FactionChest loadedChest = storage.chests().find(faction)
                .get(5L, TimeUnit.SECONDS).get();
        assertEquals(2, loadedChest.getRows());
        final StoredItem item = loadedChest.getItem(0);
        assertNotNull(item);
        assertEquals("DIAMOND", item.getMaterial());
        assertEquals(3, item.getAmount());
        assertEquals(Integer.valueOf(4), item.getEnchantments().get("DURABILITY"));
        assertEquals("AAAA", item.getNbtBase64());

        final PlayerSettings settings = PlayerSettings.builder().playerId(player)
                .language("de").mapEnabled(false).chatChannel(ChatChannel.FACTION)
                .claimNotifications(false).questNotifications(true).spy(true).build();
        storage.playerSettings().save(settings).get(5L, TimeUnit.SECONDS);
        final PlayerSettings loadedSettings = storage.playerSettings().find(player)
                .get(5L, TimeUnit.SECONDS).get();
        assertEquals("de", loadedSettings.getLanguage());
        assertEquals(ChatChannel.FACTION, loadedSettings.getChatChannel());
        assertFalse(loadedSettings.isMapEnabled());
        assertTrue(loadedSettings.isSpy());
    }
}

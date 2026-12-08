package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.event.EventBus;
import me.lotusfx.hyperfactions.api.event.QuestProgressEvent;
import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRole;
import me.lotusfx.hyperfactions.api.model.Money;
import me.lotusfx.hyperfactions.api.model.ObjectiveType;
import me.lotusfx.hyperfactions.api.model.QuestDefinition;
import me.lotusfx.hyperfactions.api.model.QuestObjective;
import me.lotusfx.hyperfactions.api.model.QuestProgress;
import me.lotusfx.hyperfactions.api.model.QuestReward;
import me.lotusfx.hyperfactions.api.model.QuestScope;
import me.lotusfx.hyperfactions.api.model.QuestState;
import me.lotusfx.hyperfactions.api.model.RewardType;
import me.lotusfx.hyperfactions.api.model.StoredItem;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.ActionResult;
import me.lotusfx.hyperfactions.api.service.EconomyService;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.api.service.OperationResult;
import me.lotusfx.hyperfactions.api.service.QuestService;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.core.config.Settings;
import me.lotusfx.hyperfactions.core.config.YamlConfig;
import me.lotusfx.hyperfactions.core.state.FactionCache;
import me.lotusfx.hyperfactions.core.text.MessageService;
import me.lotusfx.hyperfactions.core.util.Placeholders;
import me.lotusfx.hyperfactions.core.util.ResourceFiles;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Quest definitions, progress tracking and reward claiming.
 */
public final class QuestServiceImpl implements QuestService {
    private final Platform platform;
    private final Storage storage;
    private final FactionService factions;
    private final FactionCache cache;
    private final EconomyService economy;
    private final MessageService messages;
    private final EventBus events;
    private final Executor executor;
    private final Logger logger;
    private volatile Settings settings;
    private final Map<String, QuestDefinition> definitions = new ConcurrentHashMap<>();
    private final Map<String, QuestProgress> progressCache = new ConcurrentHashMap<>();

    public QuestServiceImpl(final Platform platform, final Storage storage,
                            final FactionService factions, final FactionCache cache,
                            final EconomyService economy, final MessageService messages,
                            final EventBus events, final Settings settings,
                            final Executor executor, final Logger logger) {
        this.platform = platform;
        this.storage = storage;
        this.factions = factions;
        this.cache = cache;
        this.economy = economy;
        this.messages = messages;
        this.events = events;
        this.settings = settings;
        this.executor = executor;
        this.logger = logger;
        loadDefinitions(platform.getDataDirectory());
    }

    public void reload(final Settings settings) {
        this.settings = settings;
        loadDefinitions(platform.getDataDirectory());
    }

    private void loadDefinitions(final Path dataDirectory) {
        definitions.clear();
        for (final Path file : ResourceFiles.yamlFiles(dataDirectory.resolve("quests"), logger)) {
            try {
                final QuestDefinition definition = read(file);
                if (definition != null) {
                    definitions.put(definition.getId(), definition);
                }
            } catch (IOException | RuntimeException exception) {
                logger.log(Level.WARNING, "Could not read quest file " + file, exception);
            }
        }
        if (definitions.isEmpty()) {
            for (final QuestDefinition definition : defaults()) {
                definitions.put(definition.getId(), definition);
            }
        }
        logger.info("Loaded " + definitions.size() + " quest definitions");
    }

    private QuestDefinition read(final Path file) throws IOException {
        final YamlConfig config = YamlConfig.load(file);
        final String id = config.getString("id", null);
        final String name = config.getString("name", null);
        if (id == null || name == null) {
            return null;
        }
        final List<QuestObjective> objectives = new ArrayList<>();
        for (final Object raw : config.getList("objectives")) {
            if (!(raw instanceof Map)) {
                continue;
            }
            @SuppressWarnings("unchecked")
            final YamlConfig objective = new YamlConfig((Map<String, Object>) raw);
            final ObjectiveType type;
            try {
                type = ObjectiveType.valueOf(objective.getString("type", "MINE_BLOCK")
                        .trim().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                continue;
            }
            objectives.add(new QuestObjective(type, objective.getString("target", ""),
                    Math.max(1L, objective.getLong("amount", 1L)),
                    objective.getString("description", "")));
        }
        final List<QuestReward> rewards = new ArrayList<>();
        for (final Object raw : config.getList("rewards")) {
            if (!(raw instanceof Map)) {
                continue;
            }
            @SuppressWarnings("unchecked")
            final YamlConfig reward = new YamlConfig((Map<String, Object>) raw);
            final RewardType type;
            try {
                type = RewardType.valueOf(reward.getString("type", "MONEY")
                        .trim().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                continue;
            }
            rewards.add(new QuestReward(type,
                    BigDecimal.valueOf(reward.getDouble("money", 0.0)),
                    reward.getString("value", ""), reward.getLong("amount", 0L)));
        }
        if (objectives.isEmpty()) {
            return null;
        }
        return QuestDefinition.builder()
                .id(id)
                .name(name)
                .description(config.getString("description", ""))
                .icon(config.getString("icon", "PAPER"))
                .category(config.getString("category", "general"))
                .scope(config.getEnum("scope", QuestScope.class, QuestScope.PLAYER))
                .repeatable(config.getBoolean("repeatable", false))
                .cooldownSeconds(config.getLong("cooldown-seconds", 0L))
                .requiredLevel(config.getInt("required-level", 1))
                .objectives(objectives)
                .rewards(rewards)
                .enabled(config.getBoolean("enabled", true))
                .sortOrder(config.getInt("sort-order", 0))
                .build();
    }

    private List<QuestDefinition> defaults() {
        final List<QuestDefinition> result = new ArrayList<>();
        result.add(QuestDefinition.builder().id("first_claim").name("Homestead")
                .category("faction").scope(QuestScope.FACTION).icon("GRASS_BLOCK")
                .description("Claim your first chunk of land.")
                .objective(new QuestObjective(ObjectiveType.CLAIM_CHUNK, "*", 1, "Claim 1 chunk"))
                .reward(QuestReward.money(BigDecimal.valueOf(250)))
                .reward(QuestReward.questPoints(5)).sortOrder(1).build());
        result.add(QuestDefinition.builder().id("miner").name("Deep Miner")
                .category("gathering").scope(QuestScope.PLAYER).repeatable(true)
                .cooldownSeconds(3600).icon("IRON_PICKAXE")
                .description("Mine stone and cobblestone for the faction.")
                .objective(new QuestObjective(ObjectiveType.MINE_BLOCK, "STONE", 64, "Mine 64 stone"))
                .reward(QuestReward.money(BigDecimal.valueOf(150)))
                .reward(QuestReward.xp(30)).sortOrder(2).build());
        result.add(QuestDefinition.builder().id("hunter").name("Monster Hunter")
                .category("combat").scope(QuestScope.PLAYER).repeatable(true)
                .cooldownSeconds(1800).icon("BOW")
                .description("Clear hostile mobs around your territory.")
                .objective(new QuestObjective(ObjectiveType.KILL_MOB, "ZOMBIE", 10, "Kill 10 zombies"))
                .objective(new QuestObjective(ObjectiveType.KILL_MOB, "SKELETON", 10, "Kill 10 skeletons"))
                .reward(QuestReward.money(BigDecimal.valueOf(200)))
                .reward(QuestReward.xp(50)).sortOrder(3).build());
        result.add(QuestDefinition.builder().id("builder").name("Master Builder")
                .category("building").scope(QuestScope.PLAYER).icon("BRICKS")
                .description("Place blocks to improve your faction home.")
                .objective(new QuestObjective(ObjectiveType.PLACE_BLOCK, "*", 128, "Place 128 blocks"))
                .reward(QuestReward.money(BigDecimal.valueOf(300)))
                .reward(QuestReward.questPoints(10)).sortOrder(4).build());
        result.add(QuestDefinition.builder().id("war_hero").name("War Hero")
                .category("faction").scope(QuestScope.FACTION).icon("IRON_SWORD")
                .description("Win a war for your faction.")
                .objective(new QuestObjective(ObjectiveType.WIN_WAR, "*", 1, "Win 1 war"))
                .reward(QuestReward.money(BigDecimal.valueOf(1000)))
                .reward(QuestReward.power(2)).sortOrder(5).build());
        result.add(QuestDefinition.builder().id("diplomat").name("Diplomat")
                .category("social").scope(QuestScope.FACTION).icon("WRITABLE_BOOK")
                .description("Recruit a new member to your faction.")
                .objective(new QuestObjective(ObjectiveType.RECRUIT_MEMBER, "*", 1, "Recruit 1 member"))
                .reward(QuestReward.money(BigDecimal.valueOf(500)))
                .reward(QuestReward.questPoints(15)).sortOrder(6).build());
        return result;
    }

    @Override
    public Collection<QuestDefinition> getDefinitions() {
        return Collections.unmodifiableCollection(definitions.values());
    }

    @Override
    public Optional<QuestDefinition> getDefinition(final String questId) {
        return Optional.ofNullable(definitions.get(questId));
    }

    @Override
    public CompletableFuture<ActionResult<QuestProgress>> start(final PlatformPlayer player,
                                                                final String questId) {
        return CompletableFuture.supplyAsync(() -> {
            final QuestDefinition definition = definitions.get(questId);
            if (!settings.getQuests().isEnabled() || definition == null || !definition.isEnabled()) {
                return ActionResult.failure(OperationResult.DISABLED);
            }
            final UUID ownerId;
            if (definition.getScope() == QuestScope.FACTION) {
                final Optional<Faction> faction = factions.getByPlayer(player.getId());
                if (!faction.isPresent()) {
                    return ActionResult.failure(OperationResult.NO_FACTION);
                }
                ownerId = faction.get().getId();
                final Optional<FactionMember> member = factions.getMember(player.getId());
                if (!member.isPresent() || !member.get().getRole().atLeast(
                        settings.getPermissions().requiredFor("quest", FactionRole.MEMBER))) {
                    return ActionResult.failure(OperationResult.NO_PERMISSION);
                }
            } else {
                ownerId = player.getId();
            }
            final String key = key(ownerId, questId);
            final QuestProgress existing = progressCache.get(key);
            if (existing != null && (existing.getState() == QuestState.ACTIVE
                    || existing.getState() == QuestState.COMPLETED)) {
                return ActionResult.failure(OperationResult.LIMIT_REACHED);
            }
            final List<QuestProgress> all = loadOwner(ownerId);
            int active = 0;
            for (final QuestProgress progress : all) {
                if (progress.getState() == QuestState.ACTIVE) {
                    active++;
                }
                if (progress.getQuestId().equals(questId)) {
                    if (!definition.isRepeatable() && progress.getState() == QuestState.CLAIMED) {
                        return ActionResult.failure(OperationResult.LIMIT_REACHED);
                    }
                    if (definition.isRepeatable() && progress.getClaimedAt() != null
                            && progress.getClaimedAt().plusSeconds(definition.getCooldownSeconds())
                            .isAfter(Instant.now())) {
                        return ActionResult.failure(OperationResult.COOLDOWN);
                    }
                }
            }
            if (active >= settings.getQuests().getMaxActive()) {
                return ActionResult.failure(OperationResult.LIMIT_REACHED);
            }
            final QuestProgress progress = QuestProgress.builder()
                    .ownerId(ownerId)
                    .questId(questId)
                    .state(QuestState.ACTIVE)
                    .build();
            try {
                storage.questProgress().save(progress).join();
                progressCache.put(key, progress);
                return ActionResult.success(progress);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not start quest " + questId, exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<QuestProgress> getProgress(final UUID ownerId, final String questId) {
        final QuestProgress cached = progressCache.get(key(ownerId, questId));
        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }
        return CompletableFuture.supplyAsync(() -> {
            try {
                final Optional<QuestProgress> stored = storage.questProgress()
                        .find(ownerId, questId).join();
                if (stored.isPresent()) {
                    progressCache.put(key(ownerId, questId), stored.get());
                    return stored.get();
                }
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not load quest progress", exception.getCause());
            }
            return QuestProgress.builder().ownerId(ownerId).questId(questId)
                    .state(QuestState.NOT_STARTED).build();
        }, executor);
    }

    @Override
    public CompletableFuture<List<QuestProgress>> getProgress(final UUID ownerId) {
        return CompletableFuture.supplyAsync(() -> loadOwner(ownerId), executor);
    }

    @Override
    public CompletableFuture<ActionResult<Void>> claimRewards(final PlatformPlayer player,
                                                              final String questId) {
        return CompletableFuture.supplyAsync(() -> {
            final QuestDefinition definition = definitions.get(questId);
            if (definition == null) {
                return ActionResult.failure(OperationResult.TARGET_NOT_FOUND);
            }
            final UUID ownerId;
            if (definition.getScope() == QuestScope.FACTION) {
                final Optional<Faction> faction = factions.getByPlayer(player.getId());
                if (!faction.isPresent()) {
                    return ActionResult.failure(OperationResult.NO_FACTION);
                }
                ownerId = faction.get().getId();
            } else {
                ownerId = player.getId();
            }
            final QuestProgress progress;
            try {
                progress = getProgress(ownerId, questId).join();
            } catch (CompletionException exception) {
                return ActionResult.failure(OperationResult.ERROR);
            }
            if (progress.getState() != QuestState.COMPLETED || !progress.isComplete(definition)) {
                return ActionResult.failure(OperationResult.COOLDOWN);
            }
            for (final QuestReward reward : definition.getRewards()) {
                grant(player, definition.getScope(), ownerId, reward);
            }
            final QuestProgress claimed = progress.toBuilder()
                    .state(QuestState.CLAIMED)
                    .claimedAt(Instant.now())
                    .build();
            try {
                storage.questProgress().save(claimed).join();
                progressCache.put(key(ownerId, questId), claimed);
                messages.send(player, "quest.claimed", Placeholders.of("quest", definition.getName()).build());
                return ActionResult.success();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not claim quest", exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    private void grant(final PlatformPlayer player, final QuestScope scope, final UUID ownerId,
                       final QuestReward reward) {
        final AccountType account = scope == QuestScope.FACTION ? AccountType.FACTION : AccountType.PLAYER;
        final String accountOwner = scope == QuestScope.FACTION ? ownerId.toString() : player.getId().toString();
        switch (reward.getType()) {
            case MONEY:
                if (reward.getMoney().signum() > 0) {
                    economy.deposit(account, accountOwner,
                            Money.of(reward.getMoney(), settings.getEconomy().getCurrency()),
                            "quest-reward", player.getId());
                }
                break;
            case XP:
                if (reward.getAmount() > 0) {
                    platform.runSync(() -> player.giveExperience((int) Math.min(Integer.MAX_VALUE,
                            reward.getAmount())));
                }
                break;
            case FACTION_POWER:
                if (scope == QuestScope.FACTION && reward.getAmount() > 0) {
                    cache.faction(ownerId).ifPresent(faction -> {
                        try {
                            cache.index(storage.factions().save(faction.toBuilder()
                                    .powerBoost(faction.getPowerBoost() + reward.getAmount())
                                    .build()).join());
                        } catch (CompletionException exception) {
                            logger.log(Level.WARNING, "Could not grant faction power", exception.getCause());
                        }
                    });
                }
                break;
            case QUEST_POINTS:
                factions.getMember(player.getId()).ifPresent(member -> factions.updateMember(
                        member.toBuilder().questPoints(member.getQuestPoints() + reward.getAmount()).build()));
                break;
            case ITEM:
                final int colon = reward.getValue().indexOf(':');
                final String material = colon < 0 ? reward.getValue() : reward.getValue().substring(0, colon);
                final int amount = colon < 0 ? Math.max(1, (int) reward.getAmount())
                        : parseAmount(reward.getValue().substring(colon + 1), 1);
                if (!material.isEmpty()) {
                    platform.runSync(() -> player.giveItem(StoredItem.of(material, amount)));
                }
                break;
            case COMMAND:
                if (!reward.getValue().isEmpty()) {
                    platform.runSync(() -> player.performCommand(reward.getValue()));
                }
                break;
            default:
                break;
        }
    }

    @Override
    public void track(final PlatformPlayer player, final ObjectiveType type, final String target,
                      final long amount) {
        if (player == null || !settings.getQuests().isEnabled()) {
            return;
        }
        trackOwner(player.getId(), player, type, target, amount);
        factions.getByPlayer(player.getId()).ifPresent(faction ->
                trackOwner(faction.getId(), null, type, target, amount));
    }

    @Override
    public void trackFaction(final UUID factionId, final ObjectiveType type, final String target,
                             final long amount) {
        trackOwner(factionId, null, type, target, amount);
    }

    private void trackOwner(final UUID ownerId, final PlatformPlayer player,
                            final ObjectiveType type, final String target, final long amount) {
        if (amount <= 0) {
            return;
        }
        for (final QuestProgress progress : new ArrayList<>(progressCache.values())) {
            if (!progress.getOwnerId().equals(ownerId) || progress.getState() != QuestState.ACTIVE) {
                continue;
            }
            final QuestDefinition definition = definitions.get(progress.getQuestId());
            if (definition == null) {
                continue;
            }
            boolean changed = false;
            QuestProgress.Builder builder = progress.toBuilder();
            for (int i = 0; i < definition.getObjectives().size(); i++) {
                final QuestObjective objective = definition.getObjectives().get(i);
                if (!objective.matches(type, target)) {
                    continue;
                }
                final long current = progress.getProgress(i);
                if (current >= objective.getAmount()) {
                    continue;
                }
                final long next = Math.min(objective.getAmount(), current + amount);
                builder = builder.objective(i, next);
                changed = true;
                events.publish(new QuestProgressEvent(ownerId, definition.getId(), i, next,
                        objective.getAmount()));
            }
            if (!changed) {
                continue;
            }
            QuestProgress updated = builder.build();
            if (updated.isComplete(definition)) {
                updated = updated.toBuilder().state(QuestState.COMPLETED)
                        .completedAt(Instant.now()).build();
                if (player != null) {
                    messages.send(player, "quest.completed", Placeholders.of(
                            "quest", definition.getName()).build());
                }
            }
            progressCache.put(key(ownerId, definition.getId()), updated);
            final QuestProgress toSave = updated;
            CompletableFuture.runAsync(() -> {
                try {
                    storage.questProgress().save(toSave).join();
                } catch (CompletionException exception) {
                    logger.log(Level.WARNING, "Could not save quest progress", exception.getCause());
                }
            }, executor);
        }
    }

    @Override
    public CompletableFuture<Void> reload() {
        return CompletableFuture.runAsync(() -> loadDefinitions(platform.getDataDirectory()), executor);
    }

    private List<QuestProgress> loadOwner(final UUID ownerId) {
        try {
            final List<QuestProgress> stored = storage.questProgress().findByOwner(ownerId).join();
            for (final QuestProgress progress : stored) {
                progressCache.put(key(ownerId, progress.getQuestId()), progress);
            }
            return stored;
        } catch (CompletionException exception) {
            logger.log(Level.WARNING, "Could not load quests for " + ownerId, exception.getCause());
            return Collections.emptyList();
        }
    }

    private static String key(final UUID ownerId, final String questId) {
        return ownerId + "\u0000" + questId;
    }

    private static int parseAmount(final String value, final int fallback) {
        try {
            return Math.max(1, Integer.parseInt(value.trim()));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }
}

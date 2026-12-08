package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRole;
import me.lotusfx.hyperfactions.api.model.FactionUpgrade;
import me.lotusfx.hyperfactions.api.model.Money;
import me.lotusfx.hyperfactions.api.model.UpgradeDefinition;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.ActionResult;
import me.lotusfx.hyperfactions.api.service.EconomyService;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.api.service.OperationResult;
import me.lotusfx.hyperfactions.api.service.UpgradeService;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.core.config.Settings;
import me.lotusfx.hyperfactions.core.config.YamlConfig;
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
 * Loads upgrade definitions from {@code upgrades/*.yml} and persists per-faction levels.
 */
public final class UpgradeServiceImpl implements UpgradeService {
    private final Platform platform;
    private final Storage storage;
    private final FactionService factions;
    private final EconomyService economy;
    private final Executor executor;
    private final Logger logger;
    private volatile Settings settings;
    private final Map<String, UpgradeDefinition> definitions = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, FactionUpgrade>> levels = new ConcurrentHashMap<>();

    public UpgradeServiceImpl(final Platform platform, final Storage storage,
                              final FactionService factions, final EconomyService economy,
                              final Settings settings, final Executor executor, final Logger logger) {
        this.platform = platform;
        this.storage = storage;
        this.factions = factions;
        this.economy = economy;
        this.settings = settings;
        this.executor = executor;
        this.logger = logger;
        loadDefinitions(platform.getDataDirectory());
    }

    public void reload(final Settings settings, final Path dataDirectory) {
        this.settings = settings;
        loadDefinitions(dataDirectory);
    }

    public void loadLevels() {
        levels.clear();
        for (final Faction faction : factions.getAll()) {
            try {
                final Map<String, FactionUpgrade> map = new ConcurrentHashMap<>();
                for (final FactionUpgrade upgrade : storage.upgrades().findByFaction(faction.getId()).join()) {
                    map.put(upgrade.getUpgradeId(), upgrade);
                }
                levels.put(faction.getId(), map);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not load upgrades for " + faction.getName(),
                        exception.getCause());
            }
        }
    }

    private void loadDefinitions(final Path dataDirectory) {
        definitions.clear();
        final Path directory = dataDirectory.resolve("upgrades");
        final List<Path> files = ResourceFiles.yamlFiles(directory, logger);
        for (final Path file : files) {
            try {
                final UpgradeDefinition definition = read(file);
                if (definition != null) {
                    definitions.put(definition.getId(), definition);
                }
            } catch (IOException | RuntimeException exception) {
                logger.log(Level.WARNING, "Could not read upgrade file " + file, exception);
            }
        }
        if (definitions.isEmpty()) {
            for (final UpgradeDefinition definition : defaults()) {
                definitions.put(definition.getId(), definition);
            }
        }
        logger.info("Loaded " + definitions.size() + " upgrade definitions");
    }

    private UpgradeDefinition read(final Path file) throws IOException {
        final YamlConfig config = YamlConfig.load(file);
        final String id = config.getString("id", null);
        final String name = config.getString("name", null);
        if (id == null || name == null) {
            logger.warning("Skipping upgrade without id/name: " + file);
            return null;
        }
        return UpgradeDefinition.builder()
                .id(id)
                .name(name)
                .description(config.getString("description", ""))
                .icon(config.getString("icon", "EXPERIENCE_BOTTLE"))
                .maxLevel(config.getInt("max-level", 5))
                .baseCost(BigDecimal.valueOf(config.getDouble("base-cost", 1000.0)))
                .costMultiplier(BigDecimal.valueOf(config.getDouble("cost-multiplier", 1.5)))
                .requiredLevel(config.getInt("required-level", 1))
                .effects(config.getDoubleMap("effects"))
                .enabled(config.getBoolean("enabled", true))
                .build();
    }

    private List<UpgradeDefinition> defaults() {
        final List<UpgradeDefinition> result = new ArrayList<>();
        result.add(UpgradeDefinition.builder()
                .id("member_slots").name("Member Slots").icon("PLAYER_HEAD")
                .description("Raise the faction member cap.").maxLevel(5)
                .baseCost(BigDecimal.valueOf(2500)).costMultiplier(BigDecimal.valueOf(1.6))
                .effect("max-members", 5).build());
        result.add(UpgradeDefinition.builder()
                .id("claim_power").name("Claim Power").icon("GRASS_BLOCK")
                .description("Extra claim headroom.").maxLevel(5)
                .baseCost(BigDecimal.valueOf(4000)).costMultiplier(BigDecimal.valueOf(1.7))
                .effect("max-claims", 10).build());
        result.add(UpgradeDefinition.builder()
                .id("war_room").name("War Room").icon("IRON_SWORD")
                .description("Bonus power while at war.").maxLevel(3)
                .baseCost(BigDecimal.valueOf(6000)).costMultiplier(BigDecimal.valueOf(1.8))
                .effect("power-bonus", 2).build());
        result.add(UpgradeDefinition.builder()
                .id("treasury").name("Treasury").icon("GOLD_INGOT")
                .description("Extra bank interest.").maxLevel(3)
                .baseCost(BigDecimal.valueOf(8000)).costMultiplier(BigDecimal.valueOf(1.8))
                .effect("bank-interest", 0.01).build());
        result.add(UpgradeDefinition.builder()
                .id("warp_slots").name("Warp Slots").icon("ENDER_PEARL")
                .description("Additional faction warps.").maxLevel(4)
                .baseCost(BigDecimal.valueOf(5000)).costMultiplier(BigDecimal.valueOf(1.5))
                .effect("warp-slots", 1).build());
        result.add(UpgradeDefinition.builder()
                .id("home_slots").name("Home Slots").icon("RED_BED")
                .description("Additional faction homes.").maxLevel(2)
                .baseCost(BigDecimal.valueOf(6000)).costMultiplier(BigDecimal.valueOf(1.5))
                .effect("home-slots", 1).build());
        return result;
    }

    @Override
    public Collection<UpgradeDefinition> getDefinitions() {
        return Collections.unmodifiableCollection(definitions.values());
    }

    @Override
    public Optional<UpgradeDefinition> getDefinition(final String upgradeId) {
        return Optional.ofNullable(definitions.get(upgradeId));
    }

    @Override
    public CompletableFuture<ActionResult<FactionUpgrade>> purchase(final PlatformPlayer player,
                                                                   final String upgradeId) {
        return CompletableFuture.supplyAsync(() -> {
            final UpgradeDefinition definition = definitions.get(upgradeId);
            if (definition == null || !definition.isEnabled() || !settings.getUpgrades().isEnabled()) {
                return ActionResult.failure(OperationResult.DISABLED);
            }
            final Optional<Faction> faction = factions.getByPlayer(player.getId());
            if (!faction.isPresent()) {
                return ActionResult.failure(OperationResult.NO_FACTION);
            }
            final Optional<FactionMember> member = factions.getMember(player.getId());
            final FactionRole required = settings.getPermissions().requiredFor("upgrade", FactionRole.OFFICER);
            if (!member.isPresent() || !member.get().getRole().atLeast(required)) {
                return ActionResult.failure(OperationResult.NO_PERMISSION);
            }
            final int current = getLevel(faction.get().getId(), upgradeId);
            if (current >= definition.getMaxLevel()) {
                return ActionResult.failure(OperationResult.LIMIT_REACHED);
            }
            if (faction.get().getLevel() < definition.getRequiredLevel()) {
                return ActionResult.failure(OperationResult.LIMIT_REACHED);
            }
            final int nextLevel = current + 1;
            final Money cost = Money.of(definition.costAt(nextLevel),
                    settings.getEconomy().getCurrency());
            if (cost.isPositive()) {
                final ActionResult<?> payment = economy.withdraw(AccountType.FACTION,
                        faction.get().getId().toString(), cost, "upgrade-" + upgradeId,
                        player.getId()).join();
                if (!payment.isSuccess()) {
                    return ActionResult.failure(payment.getResult());
                }
            }
            final FactionUpgrade upgrade = new FactionUpgrade(faction.get().getId(), upgradeId,
                    nextLevel, Instant.now());
            try {
                storage.upgrades().save(upgrade).join();
                levels.computeIfAbsent(faction.get().getId(), key -> new ConcurrentHashMap<>())
                        .put(upgradeId, upgrade);
                return ActionResult.success(upgrade);
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not purchase upgrade " + upgradeId,
                        exception.getCause());
                return ActionResult.failure(OperationResult.ERROR);
            }
        }, executor);
    }

    @Override
    public int getLevel(final UUID factionId, final String upgradeId) {
        final Map<String, FactionUpgrade> map = levels.get(factionId);
        if (map == null) {
            return 0;
        }
        final FactionUpgrade upgrade = map.get(upgradeId);
        return upgrade == null ? 0 : upgrade.getLevel();
    }

    @Override
    public double getEffect(final UUID factionId, final String effect) {
        double total = 0.0;
        for (final UpgradeDefinition definition : definitions.values()) {
            final int level = getLevel(factionId, definition.getId());
            if (level > 0) {
                total += definition.valueAt(effect, level);
            }
        }
        return total;
    }

    @Override
    public CompletableFuture<Void> reload() {
        return CompletableFuture.runAsync(() -> {
            loadDefinitions(platform.getDataDirectory());
            loadLevels();
        }, executor);
    }
}

package me.lotusfx.hyperfactions.core.config;

import me.lotusfx.hyperfactions.api.model.ClaimFlag;
import me.lotusfx.hyperfactions.api.model.FactionRole;
import me.lotusfx.hyperfactions.api.storage.StorageType;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Immutable typed snapshot of {@code config.yml}. Every service reads from one snapshot so
 * a reload can never expose half-old, half-new values.
 */
public final class Settings {
    private final Database database;
    private final Factions factions;
    private final Claims claims;
    private final Power power;
    private final Economy economy;
    private final Quests quests;
    private final Upgrades upgrades;
    private final Wars wars;
    private final Shields shields;
    private final Chat chat;
    private final Messages messages;
    private final Gui gui;
    private final Permissions permissions;
    private final Advanced advanced;

    public Settings(final YamlConfig config) {
        this.database = new Database(config.section("database"));
        this.factions = new Factions(config.section("factions"));
        this.claims = new Claims(config.section("claims"), factions);
        this.power = new Power(config.section("power"));
        this.economy = new Economy(config.section("economy"));
        this.quests = new Quests(config.section("quests"));
        this.upgrades = new Upgrades(config.section("upgrades"));
        this.wars = new Wars(config.section("wars"));
        this.shields = new Shields(config.section("shields"));
        this.chat = new Chat(config.section("chat"));
        this.messages = new Messages(config.section("messages"));
        this.gui = new Gui(config.section("gui"));
        this.permissions = new Permissions(config.section("permissions"));
        this.advanced = new Advanced(config.section("advanced"));
        validate();
    }

    private void validate() {
        if (factions.nameMin <= 0 || factions.nameMax < factions.nameMin) {
            throw new ConfigException("factions.name-min/name-max are invalid");
        }
        if (factions.tagMin < 0 || factions.tagMax < factions.tagMin) {
            throw new ConfigException("factions.tag-min/tag-max are invalid");
        }
        if (factions.maxMembers < 1) {
            throw new ConfigException("factions.max-members must be positive");
        }
        if (power.maxPower < power.startingPower) {
            throw new ConfigException("power.max-power must be >= power.starting-power");
        }
        if (claims.maxClaims < 1) {
            throw new ConfigException("claims.max-claims must be positive");
        }
        if (claims.mapWidth < 9 || claims.mapHeight < 5) {
            throw new ConfigException("claims.map-width/map-height are too small");
        }
        if (advanced.asyncThreads < 1) {
            throw new ConfigException("advanced.async-threads must be positive");
        }
    }

    public Database getDatabase() {
        return database;
    }

    public Factions getFactions() {
        return factions;
    }

    public Claims getClaims() {
        return claims;
    }

    public Power getPower() {
        return power;
    }

    public Economy getEconomy() {
        return economy;
    }

    public Quests getQuests() {
        return quests;
    }

    public Upgrades getUpgrades() {
        return upgrades;
    }

    public Wars getWars() {
        return wars;
    }

    public Shields getShields() {
        return shields;
    }

    public Chat getChat() {
        return chat;
    }

    public Messages getMessages() {
        return messages;
    }

    public Gui getGui() {
        return gui;
    }

    public Permissions getPermissions() {
        return permissions;
    }

    public Advanced getAdvanced() {
        return advanced;
    }

    public static final class Database {
        private final StorageType type;
        private final String file;
        private final String host;
        private final int port;
        private final String database;
        private final String username;
        private final String password;
        private final String tablePrefix;
        private final int poolSize;
        private final long connectionTimeoutMs;
        private final boolean useSsl;
        private final int syncIntervalSeconds;
        private final boolean autoMigrate;

        private Database(final YamlConfig config) {
            final String rawType = config.getString("type", "sqlite").trim().toLowerCase(Locale.ROOT);
            if (rawType.equals("mysql") || rawType.equals("mariadb")) {
                this.type = StorageType.MYSQL;
            } else if (rawType.equals("postgres") || rawType.equals("postgresql")) {
                this.type = StorageType.POSTGRESQL;
            } else if (rawType.equals("h2")) {
                this.type = StorageType.H2;
            } else {
                this.type = StorageType.SQLITE;
            }
            this.file = config.getString("file", "hyperfactions.db");
            this.host = config.getString("host", "127.0.0.1");
            this.port = config.getInt("port", type == StorageType.MYSQL ? 3306 : 5432);
            this.database = config.getString("database", "hyperfactions");
            this.username = config.getString("username", "root");
            this.password = config.getString("password", "");
            this.tablePrefix = config.getString("table-prefix", "hf_");
            this.poolSize = Math.max(1, config.getInt("pool-size", 8));
            this.connectionTimeoutMs = Math.max(1000L, config.getLong("connection-timeout-ms", 10_000L));
            this.useSsl = config.getBoolean("use-ssl", false);
            this.syncIntervalSeconds = Math.max(0, config.getInt("sync-interval-seconds", 0));
            this.autoMigrate = config.getBoolean("auto-migrate", true);
        }

        public StorageType getType() {
            return type;
        }

        public String getFile() {
            return file;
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

        public String getTablePrefix() {
            return tablePrefix;
        }

        public int getPoolSize() {
            return poolSize;
        }

        public long getConnectionTimeoutMs() {
            return connectionTimeoutMs;
        }

        public boolean isUseSsl() {
            return useSsl;
        }

        public int getSyncIntervalSeconds() {
            return syncIntervalSeconds;
        }

        public boolean isAutoMigrate() {
            return autoMigrate;
        }
    }

    public static final class Factions {
        private final int nameMin;
        private final int nameMax;
        private final int tagMin;
        private final int tagMax;
        private final int descriptionMax;
        private final int motdMax;
        private final int maxMembers;
        private final BigDecimal createCost;
        private final boolean openByDefault;
        private final int inviteExpirySeconds;
        private final int homeWarmupSeconds;
        private final int homeCooldownSeconds;
        private final int warpWarmupSeconds;
        private final int warpCooldownSeconds;
        private final boolean cancelTeleportOnMove;
        private final boolean cancelTeleportOnDamage;
        private final int baseHomes;
        private final int baseWarps;
        private final boolean allowColors;
        private final BigDecimal maxTaxRate;

        private Factions(final YamlConfig config) {
            this.nameMin = config.getInt("name-min", 3);
            this.nameMax = config.getInt("name-max", 32);
            this.tagMin = config.getInt("tag-min", 2);
            this.tagMax = config.getInt("tag-max", 6);
            this.descriptionMax = config.getInt("description-max", 160);
            this.motdMax = config.getInt("motd-max", 160);
            this.maxMembers = config.getInt("max-members", 50);
            this.createCost = decimal(config.getDouble("create-cost", 500.0));
            this.openByDefault = config.getBoolean("open-by-default", false);
            this.inviteExpirySeconds = config.getInt("invite-expiry-seconds", 300);
            this.homeWarmupSeconds = config.getInt("home-warmup-seconds", 5);
            this.homeCooldownSeconds = config.getInt("home-cooldown-seconds", 30);
            this.warpWarmupSeconds = config.getInt("warp-warmup-seconds", 5);
            this.warpCooldownSeconds = config.getInt("warp-cooldown-seconds", 30);
            this.cancelTeleportOnMove = config.getBoolean("cancel-teleport-on-move", true);
            this.cancelTeleportOnDamage = config.getBoolean("cancel-teleport-on-damage", true);
            this.baseHomes = config.getInt("base-homes", 1);
            this.baseWarps = config.getInt("base-warps", 3);
            this.allowColors = config.getBoolean("allow-colors", true);
            this.maxTaxRate = decimal(config.getDouble("max-tax-rate", 0.25));
        }

        public int getNameMin() { return nameMin; }
        public int getNameMax() { return nameMax; }
        public int getTagMin() { return tagMin; }
        public int getTagMax() { return tagMax; }
        public int getDescriptionMax() { return descriptionMax; }
        public int getMotdMax() { return motdMax; }
        public int getMaxMembers() { return maxMembers; }
        public BigDecimal getCreateCost() { return createCost; }
        public boolean isOpenByDefault() { return openByDefault; }
        public int getInviteExpirySeconds() { return inviteExpirySeconds; }
        public int getHomeWarmupSeconds() { return homeWarmupSeconds; }
        public int getHomeCooldownSeconds() { return homeCooldownSeconds; }
        public int getWarpWarmupSeconds() { return warpWarmupSeconds; }
        public int getWarpCooldownSeconds() { return warpCooldownSeconds; }
        public boolean isCancelTeleportOnMove() { return cancelTeleportOnMove; }
        public boolean isCancelTeleportOnDamage() { return cancelTeleportOnDamage; }
        public int getBaseHomes() { return baseHomes; }
        public int getBaseWarps() { return baseWarps; }
        public boolean isAllowColors() { return allowColors; }
        public BigDecimal getMaxTaxRate() { return maxTaxRate; }
    }

    public static final class Claims {
        private final boolean requirePower;
        private final boolean overclaim;
        private final int maxClaims;
        private final BigDecimal claimCost;
        private final BigDecimal unclaimRefund;
        private final int autoClaimMax;
        private final int mapWidth;
        private final int mapHeight;
        private final boolean notifyEntry;
        private final int notifyCooldownSeconds;
        private final Map<ClaimFlag, Boolean> defaultFlags;
        private final boolean allyBuild;
        private final boolean truceBuild;
        private final boolean neutralBuild;
        private final boolean enemyBuild;
        private final boolean allyInteract;
        private final boolean truceInteract;
        private final boolean neutralInteract;
        private final boolean enemyInteract;

        private Claims(final YamlConfig config, final Factions factions) {
            this.requirePower = config.getBoolean("require-power", true);
            this.overclaim = config.getBoolean("overclaim", true);
            this.maxClaims = config.getInt("max-claims", 100);
            this.claimCost = decimal(config.getDouble("claim-cost", 25.0));
            this.unclaimRefund = decimal(config.getDouble("unclaim-refund", 0.0));
            this.autoClaimMax = config.getInt("auto-claim-max", 50);
            this.mapWidth = config.getInt("map-width", 39);
            this.mapHeight = config.getInt("map-height", 17);
            this.notifyEntry = config.getBoolean("notify-entry", true);
            this.notifyCooldownSeconds = config.getInt("notify-cooldown-seconds", 5);
            final EnumMap<ClaimFlag, Boolean> flags = new EnumMap<>(ClaimFlag.class);
            flags.put(ClaimFlag.PVP, true);
            flags.put(ClaimFlag.EXPLOSIONS, false);
            flags.put(ClaimFlag.FIRE_SPREAD, false);
            flags.put(ClaimFlag.MOB_GRIEFING, false);
            flags.put(ClaimFlag.BUILD, false);
            flags.put(ClaimFlag.BREAK, false);
            flags.put(ClaimFlag.CONTAINERS, false);
            flags.put(ClaimFlag.INTERACT, true);
            flags.put(ClaimFlag.ENTRY, true);
            flags.put(ClaimFlag.MONSTER_SPAWNING, true);
            flags.put(ClaimFlag.ANIMAL_SPAWNING, true);
            flags.put(ClaimFlag.TELEPORT, true);
            final YamlConfig flagSection = config.section("default-flags");
            for (final ClaimFlag flag : ClaimFlag.values()) {
                final String value = flagSection.getString(flag.name().toLowerCase(Locale.ROOT).replace('_', '-'), null);
                if (value != null) {
                    flags.put(flag, Boolean.parseBoolean(value));
                }
            }
            this.defaultFlags = Collections.unmodifiableMap(flags);
            this.allyBuild = config.getBoolean("relation-build.ally", false);
            this.truceBuild = config.getBoolean("relation-build.truce", false);
            this.neutralBuild = config.getBoolean("relation-build.neutral", false);
            this.enemyBuild = config.getBoolean("relation-build.enemy", false);
            this.allyInteract = config.getBoolean("relation-interact.ally", false);
            this.truceInteract = config.getBoolean("relation-interact.truce", false);
            this.neutralInteract = config.getBoolean("relation-interact.neutral", false);
            this.enemyInteract = config.getBoolean("relation-interact.enemy", false);
        }

        public boolean isRequirePower() { return requirePower; }
        public boolean isOverclaim() { return overclaim; }
        public int getMaxClaims() { return maxClaims; }
        public BigDecimal getClaimCost() { return claimCost; }
        public BigDecimal getUnclaimRefund() { return unclaimRefund; }
        public int getAutoClaimMax() { return autoClaimMax; }
        public int getMapWidth() { return mapWidth; }
        public int getMapHeight() { return mapHeight; }
        public boolean isNotifyEntry() { return notifyEntry; }
        public int getNotifyCooldownSeconds() { return notifyCooldownSeconds; }
        public Map<ClaimFlag, Boolean> getDefaultFlags() { return defaultFlags; }
        public boolean isAllyBuild() { return allyBuild; }
        public boolean isTruceBuild() { return truceBuild; }
        public boolean isNeutralBuild() { return neutralBuild; }
        public boolean isEnemyBuild() { return enemyBuild; }
        public boolean isAllyInteract() { return allyInteract; }
        public boolean isTruceInteract() { return truceInteract; }
        public boolean isNeutralInteract() { return neutralInteract; }
        public boolean isEnemyInteract() { return enemyInteract; }
    }

    public static final class Power {
        private final double startingPower;
        private final double maxPower;
        private final double regenPerHour;
        private final int regenIntervalMinutes;
        private final double deathLoss;
        private final double killGain;
        private final double minPower;
        private final boolean offlineRegen;

        private Power(final YamlConfig config) {
            this.startingPower = config.getDouble("starting-power", 10.0);
            this.maxPower = config.getDouble("max-power", 10.0);
            this.regenPerHour = config.getDouble("regen-per-hour", 1.0);
            this.regenIntervalMinutes = Math.max(1, config.getInt("regen-interval-minutes", 60));
            this.deathLoss = config.getDouble("death-loss", 1.0);
            this.killGain = config.getDouble("kill-gain", 1.0);
            this.minPower = config.getDouble("min-power", 0.0);
            this.offlineRegen = config.getBoolean("offline-regen", true);
        }

        public double getStartingPower() { return startingPower; }
        public double getMaxPower() { return maxPower; }
        public double getRegenPerHour() { return regenPerHour; }
        public int getRegenIntervalMinutes() { return regenIntervalMinutes; }
        public double getDeathLoss() { return deathLoss; }
        public double getKillGain() { return killGain; }
        public double getMinPower() { return minPower; }
        public boolean isOfflineRegen() { return offlineRegen; }
    }

    public static final class Economy {
        private final String currency;
        private final BigDecimal startingBalance;
        private final boolean useVault;
        private final BigDecimal homeCost;
        private final BigDecimal warpCost;
        private final boolean taxEnabled;
        private final int taxIntervalMinutes;
        private final double bankInterestPercent;

        private Economy(final YamlConfig config) {
            this.currency = config.getString("currency", "coins");
            this.startingBalance = decimal(config.getDouble("starting-balance", 100.0));
            this.useVault = config.getBoolean("use-vault", true);
            this.homeCost = decimal(config.getDouble("home-cost", 0.0));
            this.warpCost = decimal(config.getDouble("warp-cost", 0.0));
            this.taxEnabled = config.getBoolean("taxes.enabled", false);
            this.taxIntervalMinutes = Math.max(1, config.getInt("taxes.interval-minutes", 60));
            this.bankInterestPercent = config.getDouble("bank-interest-percent", 0.0);
        }

        public String getCurrency() { return currency; }
        public BigDecimal getStartingBalance() { return startingBalance; }
        public boolean isUseVault() { return useVault; }
        public BigDecimal getHomeCost() { return homeCost; }
        public BigDecimal getWarpCost() { return warpCost; }
        public boolean isTaxEnabled() { return taxEnabled; }
        public int getTaxIntervalMinutes() { return taxIntervalMinutes; }
        public double getBankInterestPercent() { return bankInterestPercent; }
    }

    public static final class Quests {
        private final boolean enabled;
        private final int maxActive;
        private final boolean notifyProgress;
        private final boolean resetOnLeave;

        private Quests(final YamlConfig config) {
            this.enabled = config.getBoolean("enabled", true);
            this.maxActive = config.getInt("max-active", 5);
            this.notifyProgress = config.getBoolean("notify-progress", true);
            this.resetOnLeave = config.getBoolean("reset-on-leave", false);
        }

        public boolean isEnabled() { return enabled; }
        public int getMaxActive() { return maxActive; }
        public boolean isNotifyProgress() { return notifyProgress; }
        public boolean isResetOnLeave() { return resetOnLeave; }
    }

    public static final class Upgrades {
        private final boolean enabled;

        private Upgrades(final YamlConfig config) {
            this.enabled = config.getBoolean("enabled", true);
        }

        public boolean isEnabled() { return enabled; }
    }

    public static final class Wars {
        private final boolean enabled;
        private final BigDecimal declareCost;
        private final int durationHours;
        private final int cooldownHours;
        private final int scorePerKill;
        private final int scorePerClaim;
        private final BigDecimal winnerReward;
        private final boolean siegeEnabled;
        private final int siegeDurationMinutes;
        private final double siegeProgressPerSecond;
        private final boolean breakShieldOnWar;

        private Wars(final YamlConfig config) {
            this.enabled = config.getBoolean("enabled", true);
            this.declareCost = decimal(config.getDouble("declare-cost", 1000.0));
            this.durationHours = config.getInt("duration-hours", 24);
            this.cooldownHours = config.getInt("cooldown-hours", 12);
            this.scorePerKill = config.getInt("score-per-kill", 1);
            this.scorePerClaim = config.getInt("score-per-claim", 5);
            this.winnerReward = decimal(config.getDouble("winner-reward", 2500.0));
            this.siegeEnabled = config.getBoolean("sieges.enabled", true);
            this.siegeDurationMinutes = config.getInt("sieges.duration-minutes", 30);
            this.siegeProgressPerSecond = config.getDouble("sieges.progress-per-second", 0.1);
            this.breakShieldOnWar = config.getBoolean("sieges.break-shield-on-war", true);
        }

        public boolean isEnabled() { return enabled; }
        public BigDecimal getDeclareCost() { return declareCost; }
        public int getDurationHours() { return durationHours; }
        public int getCooldownHours() { return cooldownHours; }
        public int getScorePerKill() { return scorePerKill; }
        public int getScorePerClaim() { return scorePerClaim; }
        public BigDecimal getWinnerReward() { return winnerReward; }
        public boolean isSiegeEnabled() { return siegeEnabled; }
        public int getSiegeDurationMinutes() { return siegeDurationMinutes; }
        public double getSiegeProgressPerSecond() { return siegeProgressPerSecond; }
        public boolean isBreakShieldOnWar() { return breakShieldOnWar; }
    }

    public static final class Shields {
        private final boolean enabled;
        private final int newFactionHours;
        private final BigDecimal purchaseCost;
        private final int purchaseHours;
        private final int maxHours;

        private Shields(final YamlConfig config) {
            this.enabled = config.getBoolean("enabled", true);
            this.newFactionHours = config.getInt("new-faction-hours", 24);
            this.purchaseCost = decimal(config.getDouble("purchase-cost", 2500.0));
            this.purchaseHours = config.getInt("purchase-hours", 12);
            this.maxHours = config.getInt("max-hours", 72);
        }

        public boolean isEnabled() { return enabled; }
        public int getNewFactionHours() { return newFactionHours; }
        public BigDecimal getPurchaseCost() { return purchaseCost; }
        public int getPurchaseHours() { return purchaseHours; }
        public int getMaxHours() { return maxHours; }
    }

    public static final class Chat {
        private final boolean enabled;
        private final int localRadius;
        private final String spyPermission;
        private final Map<String, String> formats;

        private Chat(final YamlConfig config) {
            this.enabled = config.getBoolean("enabled", true);
            this.localRadius = config.getInt("local-radius", 200);
            this.spyPermission = config.getString("spy-permission", "hyperfactions.chat.spy");
            final Map<String, String> defaults = new LinkedHashMap<>();
            defaults.put("global", "<gray>[G]</gray> <white>%player%</white><gray>:</gray> <white>%message%</white>");
            defaults.put("local", "<gray>[L]</gray> <white>%player%</white><gray>:</gray> <white>%message%</white>");
            defaults.put("faction", "<dark_aqua>[F]</dark_aqua> <aqua>%player%</aqua><gray>:</gray> <white>%message%</white>");
            defaults.put("ally", "<dark_purple>[A]</dark_purple> <light_purple>%player%</light_purple><gray>:</gray> <white>%message%</white>");
            defaults.put("truce", "<dark_green>[T]</dark_green> <green>%player%</green><gray>:</gray> <white>%message%</white>");
            final Map<String, String> loaded = new LinkedHashMap<>(defaults);
            loaded.putAll(config.getStringMap("formats"));
            this.formats = Collections.unmodifiableMap(loaded);
        }

        public boolean isEnabled() { return enabled; }
        public int getLocalRadius() { return localRadius; }
        public String getSpyPermission() { return spyPermission; }
        public Map<String, String> getFormats() { return formats; }
    }

    public static final class Messages {
        private final String defaultLanguage;
        private final String fallbackLanguage;
        private final boolean usePlayerLocale;
        private final String prefix;

        private Messages(final YamlConfig config) {
            this.defaultLanguage = config.getString("default-language", "en");
            this.fallbackLanguage = config.getString("fallback-language", "en");
            this.usePlayerLocale = config.getBoolean("use-player-locale", true);
            this.prefix = config.getString("prefix", "<gray>[<gold>HyperFactions</gold>]</gray> ");
        }

        public String getDefaultLanguage() { return defaultLanguage; }
        public String getFallbackLanguage() { return fallbackLanguage; }
        public boolean isUsePlayerLocale() { return usePlayerLocale; }
        public String getPrefix() { return prefix; }
    }

    public static final class Gui {
        private final boolean enabled;
        private final String defaultMenu;
        private final String openSound;
        private final String clickSound;
        private final String closeSound;

        private Gui(final YamlConfig config) {
            this.enabled = config.getBoolean("enabled", true);
            this.defaultMenu = config.getString("default-menu", "main");
            this.openSound = config.getString("sounds.open", "BLOCK_CHEST_OPEN");
            this.clickSound = config.getString("sounds.click", "UI_BUTTON_CLICK");
            this.closeSound = config.getString("sounds.close", "BLOCK_CHEST_CLOSE");
        }

        public boolean isEnabled() { return enabled; }
        public String getDefaultMenu() { return defaultMenu; }
        public String getOpenSound() { return openSound; }
        public String getClickSound() { return clickSound; }
        public String getCloseSound() { return closeSound; }
    }

    public static final class Permissions {
        private final Map<String, FactionRole> actionMinimumRole;

        private Permissions(final YamlConfig config) {
            final Map<String, FactionRole> defaults = new LinkedHashMap<>();
            defaults.put("disband", FactionRole.LEADER);
            defaults.put("invite", FactionRole.OFFICER);
            defaults.put("kick", FactionRole.OFFICER);
            defaults.put("promote", FactionRole.OFFICER);
            defaults.put("demote", FactionRole.OFFICER);
            defaults.put("ban", FactionRole.OFFICER);
            defaults.put("unban", FactionRole.OFFICER);
            defaults.put("claim", FactionRole.MEMBER);
            defaults.put("unclaim", FactionRole.MEMBER);
            defaults.put("sethome", FactionRole.OFFICER);
            defaults.put("home", FactionRole.MEMBER);
            defaults.put("setwarp", FactionRole.OFFICER);
            defaults.put("delwarp", FactionRole.OFFICER);
            defaults.put("warp", FactionRole.MEMBER);
            defaults.put("bank", FactionRole.MEMBER);
            defaults.put("deposit", FactionRole.MEMBER);
            defaults.put("withdraw", FactionRole.OFFICER);
            defaults.put("relation", FactionRole.OFFICER);
            defaults.put("quest", FactionRole.MEMBER);
            defaults.put("upgrade", FactionRole.OFFICER);
            defaults.put("war", FactionRole.LEADER);
            defaults.put("siege", FactionRole.OFFICER);
            defaults.put("chest", FactionRole.MEMBER);
            defaults.put("tax", FactionRole.LEADER);
            for (final Map.Entry<String, String> entry : config.getStringMap("actions").entrySet()) {
                try {
                    defaults.put(entry.getKey(), FactionRole.valueOf(entry.getValue().trim().toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException ignored) {
                    throw new ConfigException("permissions.actions." + entry.getKey() + " is not a valid role");
                }
            }
            this.actionMinimumRole = Collections.unmodifiableMap(defaults);
        }

        public Map<String, FactionRole> getActionMinimumRole() {
            return actionMinimumRole;
        }

        public FactionRole requiredFor(final String action, final FactionRole fallback) {
            return actionMinimumRole.getOrDefault(action, fallback);
        }
    }

    public static final class Advanced {
        private final int asyncThreads;
        private final boolean debug;
        private final int autosaveMinutes;
        private final int cacheRefreshSeconds;
        private final int commandCooldownSeconds;
        private final boolean validateResources;

        private Advanced(final YamlConfig config) {
            final int cores = Runtime.getRuntime().availableProcessors();
            this.asyncThreads = Math.max(1, config.getInt("async-threads", Math.max(2, Math.min(8, cores / 2))));
            this.debug = config.getBoolean("debug", false);
            this.autosaveMinutes = Math.max(0, config.getInt("autosave-minutes", 5));
            this.cacheRefreshSeconds = Math.max(0, config.getInt("cache-refresh-seconds", 0));
            this.commandCooldownSeconds = Math.max(0, config.getInt("command-cooldown-seconds", 1));
            this.validateResources = config.getBoolean("validate-resources", true);
        }

        public int getAsyncThreads() { return asyncThreads; }
        public boolean isDebug() { return debug; }
        public int getAutosaveMinutes() { return autosaveMinutes; }
        public int getCacheRefreshSeconds() { return cacheRefreshSeconds; }
        public int getCommandCooldownSeconds() { return commandCooldownSeconds; }
        public boolean isValidateResources() { return validateResources; }
    }

    private static BigDecimal decimal(final double value) {
        return BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}

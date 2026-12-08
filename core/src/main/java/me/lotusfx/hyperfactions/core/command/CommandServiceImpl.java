package me.lotusfx.hyperfactions.core.command;

import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.ChunkKey;
import me.lotusfx.hyperfactions.api.model.Claim;
import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRelation;
import me.lotusfx.hyperfactions.api.model.FactionRole;
import me.lotusfx.hyperfactions.api.model.FactionUpgrade;
import me.lotusfx.hyperfactions.api.model.LeaderboardEntry;
import me.lotusfx.hyperfactions.api.model.Money;
import me.lotusfx.hyperfactions.api.model.QuestDefinition;
import me.lotusfx.hyperfactions.api.model.QuestProgress;
import me.lotusfx.hyperfactions.api.model.Siege;
import me.lotusfx.hyperfactions.api.model.UpgradeDefinition;
import me.lotusfx.hyperfactions.api.model.Warp;
import me.lotusfx.hyperfactions.api.platform.CommandExecutor;
import me.lotusfx.hyperfactions.api.platform.CommandSource;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.ActionResult;
import me.lotusfx.hyperfactions.api.service.OperationResult;
import me.lotusfx.hyperfactions.core.config.Settings;
import me.lotusfx.hyperfactions.core.config.YamlConfig;
import me.lotusfx.hyperfactions.core.util.Placeholders;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The root faction command. The command tree is built in code for type safety, while
 * {@code commands.yml} can override aliases, permissions, usage strings and player-only
 * flags without recompiling.
 */
public final class CommandServiceImpl implements CommandExecutor {
    private final CommandServices services;
    private final Logger logger;
    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private final Map<String, Entry> byAlias = new LinkedHashMap<>();
    private volatile String rootName = "faction";
    private volatile List<String> rootAliases = Arrays.asList("f", "fac");

    public CommandServiceImpl(final CommandServices services, final Path dataDirectory,
                              final Logger logger) {
        this.services = services;
        this.logger = logger;
        registerDefaults();
        loadConfiguration(dataDirectory.resolve("commands.yml"));
    }

    private void registerDefaults() {
        entry("help", "help [page]", 0, 1, false, "h", "?");
        entry("create", "create <name>", 1, 1, true, "new", "found");
        entry("disband", "disband", 0, 0, true);
        entry("rename", "rename <name>", 1, 1, true);
        entry("tag", "tag <tag>", 1, 1, true);
        entry("desc", "desc <description>", 1, 32, true, "description");
        entry("motd", "motd <message>", 1, 32, true);
        entry("open", "open [on|off]", 0, 1, true);
        entry("invite", "invite <player>", 1, 1, true);
        entry("join", "join <faction>", 1, 1, true, "accept");
        entry("leave", "leave", 0, 0, true);
        entry("kick", "kick <player>", 1, 1, true);
        entry("promote", "promote <player>", 1, 1, true);
        entry("demote", "demote <player>", 1, 1, true);
        entry("transfer", "transfer <player>", 1, 1, true);
        entry("ban", "ban <player> [reason]", 1, 16, true);
        entry("unban", "unban <player>", 1, 1, true);
        entry("info", "info [faction]", 0, 1, false, "show", "who");
        entry("list", "list [page]", 0, 1, false);
        entry("members", "members", 0, 0, false);
        entry("claim", "claim [radius]", 0, 1, true);
        entry("unclaim", "unclaim", 0, 0, true);
        entry("unclaimall", "unclaimall", 0, 0, true);
        entry("autoclaim", "autoclaim [radius]", 0, 1, true);
        entry("map", "map", 0, 0, true, "m");
        entry("power", "power [faction]", 0, 1, false, "p");
        entry("sethome", "sethome [name]", 0, 1, true);
        entry("home", "home [name]", 0, 1, true);
        entry("delhome", "delhome <name>", 1, 1, true);
        entry("homes", "homes", 0, 0, true);
        entry("setwarp", "setwarp <name> [password]", 1, 2, true);
        entry("warp", "warp <name> [password]", 1, 2, true);
        entry("delwarp", "delwarp <name>", 1, 1, true);
        entry("warps", "warps", 0, 0, true);
        entry("bank", "bank", 0, 0, true);
        entry("deposit", "deposit <amount>", 1, 1, true, "dep");
        entry("withdraw", "withdraw <amount>", 1, 1, true);
        entry("ally", "ally <faction>", 1, 1, true);
        entry("truce", "truce <faction>", 1, 1, true);
        entry("enemy", "enemy <faction>", 1, 1, true);
        entry("neutral", "neutral <faction>", 1, 1, true);
        entry("chat", "chat <global|local|faction|ally|truce>", 1, 1, true, "ch", "channel");
        entry("quests", "quests", 0, 0, true);
        entry("quest", "quest <start|claim> <id>", 1, 2, true);
        entry("upgrades", "upgrades", 0, 0, true);
        entry("upgrade", "upgrade <id>", 1, 1, true);
        entry("war", "war <declare|list|end> [value]", 1, 2, true);
        entry("siege", "siege", 0, 0, true);
        entry("shield", "shield [buy]", 0, 1, true);
        entry("top", "top [type]", 0, 1, false);
        entry("lang", "lang <code>", 1, 1, true, "language");
        entry("gui", "gui [menu]", 0, 1, true, "menu");
        entry("chest", "chest", 0, 0, true);
        entry("admin", "admin <reload|save|version|faction> ...", 1, 8, false);
    }

    private Entry entry(final String id, final String usage, final int minArgs, final int maxArgs,
                        final boolean playerOnly, final String... aliases) {
        final Entry entry = new Entry(id, "hyperfactions.command." + id, usage, minArgs, maxArgs,
                playerOnly, Arrays.asList(aliases));
        entries.put(id, entry);
        byAlias.put(id, entry);
        for (final String alias : aliases) {
            byAlias.put(alias.toLowerCase(Locale.ROOT), entry);
        }
        return entry;
    }

    private void loadConfiguration(final Path file) {
        if (!Files.exists(file)) {
            return;
        }
        try {
            final YamlConfig config = YamlConfig.load(file);
            rootName = config.getString("command.name", rootName).toLowerCase(Locale.ROOT);
            final List<String> aliases = config.getStringList("command.aliases");
            if (!aliases.isEmpty()) {
                final List<String> cleaned = new ArrayList<>();
                for (final String alias : aliases) {
                    cleaned.add(alias.toLowerCase(Locale.ROOT));
                }
                rootAliases = cleaned;
            }
            final YamlConfig subcommands = config.section("subcommands");
            for (final Entry entry : entries.values()) {
                final YamlConfig sub = subcommands.section(entry.id);
                if (!sub.has("aliases") && !sub.has("permission") && !sub.has("usage")
                        && !sub.has("player-only")) {
                    continue;
                }
                final List<String> newAliases = sub.getStringList("aliases");
                final Entry replacement = new Entry(entry.id,
                        sub.getString("permission", entry.permission),
                        sub.getString("usage", entry.usage),
                        sub.has("min-args") ? sub.getInt("min-args", entry.minArgs) : entry.minArgs,
                        sub.has("max-args") ? sub.getInt("max-args", entry.maxArgs) : entry.maxArgs,
                        sub.getBoolean("player-only", entry.playerOnly),
                        newAliases.isEmpty() ? entry.aliases : newAliases);
                entries.put(entry.id, replacement);
            }
            byAlias.clear();
            for (final Entry entry : entries.values()) {
                byAlias.put(entry.id, entry);
                for (final String alias : entry.aliases) {
                    byAlias.put(alias.toLowerCase(Locale.ROOT), entry);
                }
            }
        } catch (Exception exception) {
            logger.log(Level.WARNING, "Could not load commands.yml; using defaults", exception);
        }
    }

    public void register() {
        services.platform.registerCommand(rootName, this,
                rootAliases.toArray(new String[0]));
    }

    public String getRootName() {
        return rootName;
    }

    @Override
    public boolean execute(final CommandSource source, final String label, final String[] args) {
        if (args.length == 0) {
            help(source, 1);
            return true;
        }
        final String token = args[0].toLowerCase(Locale.ROOT);
        final Entry entry = byAlias.get(token);
        if (entry == null) {
            services.messages.send(source, "command.unknown", Placeholders.of("input", args[0]).build());
            help(source, 1);
            return true;
        }
        if (entry.permission != null && !entry.permission.isEmpty()
                && !source.hasPermission(entry.permission)
                && !source.hasPermission("hyperfactions.admin")) {
            services.messages.send(source, "command.no-permission");
            return true;
        }
        if (entry.playerOnly && !source.isPlayer()) {
            services.messages.send(source, "command.player-only");
            return true;
        }
        final String[] rest = Arrays.copyOfRange(args, 1, args.length);
        if (rest.length < entry.minArgs || rest.length > entry.maxArgs) {
            services.messages.send(source, "command.usage",
                    Placeholders.of("usage", "/" + rootName + " " + entry.usage).build());
            return true;
        }
        final Invocation invocation = new Invocation(source, source.getPlayer().orElse(null), entry, rest);
        try {
            dispatch(invocation);
        } catch (RuntimeException exception) {
            logger.log(Level.WARNING, "Command " + entry.id + " failed", exception);
            services.messages.send(source, "result.error");
        }
        return true;
    }

    private void dispatch(final Invocation inv) {
        switch (inv.entry.id) {
            case "help": help(inv.source, intArg(inv, 0, 1)); break;
            case "create": create(inv); break;
            case "disband": disband(inv); break;
            case "rename": rename(inv); break;
            case "tag": tag(inv); break;
            case "desc": desc(inv); break;
            case "motd": motd(inv); break;
            case "open": open(inv); break;
            case "invite": invite(inv); break;
            case "join": join(inv); break;
            case "leave": leave(inv); break;
            case "kick": kick(inv); break;
            case "promote": promote(inv, true); break;
            case "demote": promote(inv, false); break;
            case "transfer": transfer(inv); break;
            case "ban": ban(inv); break;
            case "unban": unban(inv); break;
            case "info": info(inv); break;
            case "list": list(inv); break;
            case "members": members(inv); break;
            case "claim": claim(inv, 0); break;
            case "autoclaim": claim(inv, intArg(inv, 0, 1)); break;
            case "unclaim": unclaim(inv); break;
            case "unclaimall": unclaimAll(inv); break;
            case "map": map(inv); break;
            case "power": power(inv); break;
            case "sethome": sethome(inv); break;
            case "home": home(inv); break;
            case "delhome": delhome(inv); break;
            case "homes": homes(inv); break;
            case "setwarp": setwarp(inv); break;
            case "warp": warp(inv); break;
            case "delwarp": delwarp(inv); break;
            case "warps": warps(inv); break;
            case "bank": bank(inv); break;
            case "deposit": deposit(inv); break;
            case "withdraw": withdraw(inv); break;
            case "ally": relation(inv, FactionRelation.ALLY); break;
            case "truce": relation(inv, FactionRelation.TRUCE); break;
            case "enemy": relation(inv, FactionRelation.ENEMY); break;
            case "neutral": relation(inv, FactionRelation.NEUTRAL); break;
            case "chat": chat(inv); break;
            case "quests": quests(inv); break;
            case "quest": quest(inv); break;
            case "upgrades": upgrades(inv); break;
            case "upgrade": upgrade(inv); break;
            case "war": war(inv); break;
            case "siege": siege(inv); break;
            case "shield": shield(inv); break;
            case "top": top(inv); break;
            case "lang": language(inv); break;
            case "gui": gui(inv); break;
            case "chest": chest(inv); break;
            case "admin": admin(inv); break;
            default:
                services.messages.send(inv.source, "command.unknown",
                        Placeholders.of("input", inv.entry.id).build());
                break;
        }
    }

    private void help(final CommandSource source, final int requestedPage) {
        final List<Entry> visible = new ArrayList<>();
        for (final Entry entry : entries.values()) {
            if (entry.permission == null || entry.permission.isEmpty()
                    || source.hasPermission(entry.permission)
                    || source.hasPermission("hyperfactions.admin")) {
                visible.add(entry);
            }
        }
        final int pageSize = 8;
        final int pages = Math.max(1, (visible.size() + pageSize - 1) / pageSize);
        final int page = Math.max(1, Math.min(pages, requestedPage));
        services.messages.sendRaw(source, "command.help.header",
                Placeholders.of("page", String.valueOf(page), "pages", String.valueOf(pages),
                        "version", services.version).build());
        final int start = (page - 1) * pageSize;
        for (int i = start; i < Math.min(visible.size(), start + pageSize); i++) {
            final Entry entry = visible.get(i);
            services.messages.sendRaw(source, "command.help.line", Placeholders.of(
                    "usage", "/" + rootName + " " + entry.usage,
                    "description", services.messages.format(source, "command." + entry.id + ".description"))
                    .build());
        }
    }

    private void create(final Invocation inv) {
        services.factions.create(inv.player.getId(), inv.args[0]).whenComplete((result, error) ->
                services.platform.runSync(() -> {
                    if (error != null || result == null) {
                        services.messages.send(inv.source, "result.error");
                    } else if (result.isSuccess()) {
                        services.messages.send(inv.source, "faction.created",
                                Placeholders.of("faction", result.getValue().getName()).build());
                    } else {
                        services.messages.send(inv.source, resultKey(result.getResult()));
                    }
                }));
    }

    private void disband(final Invocation inv) {
        final Optional<Faction> faction = services.factions.getByPlayer(inv.player.getId());
        if (!faction.isPresent()) {
            services.messages.send(inv.source, "result.no_faction");
            return;
        }
        services.factions.disband(faction.get().getId(), inv.player.getId())
                .thenAccept(result -> services.platform.runSync(() ->
                        successOr(inv.source, result, "faction.disbanded",
                        Placeholders.of("faction", faction.get().getName()).build())));
    }

    private void rename(final Invocation inv) {
        withFaction(inv, faction -> services.factions.rename(faction.getId(), inv.player.getId(),
                inv.args[0]).thenAccept(result -> services.platform.runSync(() ->
                successOr(inv.source, result, "faction.renamed",
                        Placeholders.of("faction", inv.args[0]).build()))));
    }

    private void tag(final Invocation inv) {
        withFaction(inv, faction -> services.factions.setTag(faction.getId(), inv.player.getId(),
                inv.args[0]).thenAccept(result -> services.platform.runSync(() ->
                successOr(inv.source, result, "faction.tag-set",
                        Placeholders.of("tag", inv.args[0]).build()))));
    }

    private void desc(final Invocation inv) {
        withFaction(inv, faction -> services.factions.setDescription(faction.getId(),
                inv.player.getId(), join(inv.args, 0)).thenAccept(result -> services.platform.runSync(() ->
                successOr(inv.source, result, "faction.description-set"))));
    }

    private void motd(final Invocation inv) {
        withFaction(inv, faction -> services.factions.setMotd(faction.getId(), inv.player.getId(),
                join(inv.args, 0)).thenAccept(result -> services.platform.runSync(() ->
                successOr(inv.source, result, "faction.motd-set"))));
    }

    private void open(final Invocation inv) {
        withFaction(inv, faction -> {
            boolean open = !faction.isOpen();
            if (inv.args.length > 0) {
                open = parseBoolean(inv.args[0], faction.isOpen());
            }
            final boolean value = open;
            services.factions.setOpen(faction.getId(), inv.player.getId(), value)
                    .thenAccept(result -> services.platform.runSync(() ->
                            successOr(inv.source, result, value ? "faction.opened" : "faction.closed")));
        });
    }

    private void invite(final Invocation inv) {
        final UUID target = resolvePlayer(inv.args[0]);
        if (target == null) {
            services.messages.send(inv.source, "result.target_not_found");
            return;
        }
        withFaction(inv, faction -> services.factions.invite(faction.getId(), inv.player.getId(), target)
                .thenAccept(result -> services.platform.runSync(() ->
                        successOr(inv.source, result, "faction.invited",
                                Placeholders.of("player", inv.args[0]).build()))));
    }

    private void join(final Invocation inv) {
        final Optional<Faction> faction = services.factions.getByName(inv.args[0]);
        if (!faction.isPresent()) {
            services.messages.send(inv.source, "result.target_not_found");
            return;
        }
        services.factions.join(faction.get().getId(), inv.player.getId())
                .thenAccept(result -> services.platform.runSync(() ->
                        successOr(inv.source, result, "faction.joined",
                                Placeholders.of("faction", faction.get().getName()).build())));
    }

    private void leave(final Invocation inv) {
        services.factions.leave(inv.player.getId()).thenAccept(result ->
                services.platform.runSync(() -> successOr(inv.source, result, "faction.left")));
    }

    private void kick(final Invocation inv) {
        final UUID target = resolvePlayer(inv.args[0]);
        if (target == null) {
            services.messages.send(inv.source, "result.target_not_found");
            return;
        }
        services.factions.kick(inv.player.getId(), target).thenAccept(result ->
                services.platform.runSync(() -> successOr(inv.source, result, "faction.kicked",
                        Placeholders.of("player", inv.args[0]).build())));
    }

    private void promote(final Invocation inv, final boolean promote) {
        final UUID target = resolvePlayer(inv.args[0]);
        if (target == null) {
            services.messages.send(inv.source, "result.target_not_found");
            return;
        }
        final CompletableFuture<ActionResult<Void>> future = promote
                ? services.factions.promote(inv.player.getId(), target)
                : services.factions.demote(inv.player.getId(), target);
        future.thenAccept(result -> services.platform.runSync(() ->
                successOr(inv.source, result, promote ? "faction.promoted" : "faction.demoted",
                        Placeholders.of("player", inv.args[0]).build())));
    }

    private void transfer(final Invocation inv) {
        final UUID target = resolvePlayer(inv.args[0]);
        if (target == null) {
            services.messages.send(inv.source, "result.target_not_found");
            return;
        }
        withFaction(inv, faction -> services.factions.transferLeadership(faction.getId(),
                inv.player.getId(), target).thenAccept(result -> services.platform.runSync(() ->
                successOr(inv.source, result, "faction.transferred",
                        Placeholders.of("player", inv.args[0]).build()))));
    }

    private void ban(final Invocation inv) {
        final UUID target = resolvePlayer(inv.args[0]);
        if (target == null) {
            services.messages.send(inv.source, "result.target_not_found");
            return;
        }
        withFaction(inv, faction -> services.factions.ban(faction.getId(), inv.player.getId(),
                target, join(inv.args, 1)).thenAccept(result -> services.platform.runSync(() ->
                successOr(inv.source, result, "faction.banned",
                        Placeholders.of("player", inv.args[0]).build()))));
    }

    private void unban(final Invocation inv) {
        final UUID target = resolvePlayer(inv.args[0]);
        if (target == null) {
            services.messages.send(inv.source, "result.target_not_found");
            return;
        }
        withFaction(inv, faction -> services.factions.unban(faction.getId(), inv.player.getId(), target)
                .thenAccept(result -> services.platform.runSync(() ->
                        successOr(inv.source, result, "faction.unbanned",
                                Placeholders.of("player", inv.args[0]).build()))));
    }

    private void info(final Invocation inv) {
        final Optional<Faction> faction;
        if (inv.args.length > 0) {
            faction = services.factions.getByName(inv.args[0]);
        } else {
            faction = services.factions.getByPlayer(inv.player == null
                    ? new UUID(0, 0) : inv.player.getId());
        }
        if (!faction.isPresent()) {
            services.messages.send(inv.source, "result.no_faction");
            return;
        }
        final Faction value = faction.get();
        services.economy.getBalance(AccountType.FACTION, value.getId().toString())
                .thenAccept(balance -> services.platform.runSync(() -> printInfo(inv.source, value, balance)));
    }

    private void printInfo(final CommandSource source, final Faction faction, final Money balance) {
        final String leader = services.platform.getPlayer(faction.getLeaderId())
                .map(PlatformPlayer::getName)
                .orElseGet(() -> services.factions.getMember(faction.getLeaderId())
                        .map(FactionMember::getLastKnownName).orElse("-"));
        final List<FactionMember> members = services.factions.getMembers(faction.getId());
        final int online = services.factions.getOnlineMembers(faction.getId());
        final String relation = source.isPlayer()
                ? services.factions.getRelation(services.factions.getByPlayer(source.getPlayer().get().getId())
                .map(Faction::getId).orElse(new UUID(0, 0)), faction.getId()).name()
                : FactionRelation.NEUTRAL.name();
        services.messages.sendRaw(source, "faction.info.header",
                Placeholders.of("faction", faction.getName()).build());
        services.messages.sendRaw(source, "faction.info.name",
                Placeholders.of("faction", faction.getName(), "tag", faction.getTag()).build());
        services.messages.sendRaw(source, "faction.info.leader",
                Placeholders.of("leader", leader).build());
        services.messages.sendRaw(source, "faction.info.members",
                Placeholders.of("members", String.valueOf(members.size()),
                        "online", String.valueOf(online)).build());
        services.messages.sendRaw(source, "faction.info.power",
                Placeholders.of("power", format(services.power.getPower(faction.getId())),
                        "maxpower", format(services.power.getMaxPower(faction.getId()))).build());
        services.messages.sendRaw(source, "faction.info.claims",
                Placeholders.of("claims", String.valueOf(services.claims.getClaimCount(faction.getId())),
                        "maxclaims", String.valueOf(services.settings.getClaims().getMaxClaims())).build());
        services.messages.sendRaw(source, "faction.info.bank",
                Placeholders.of("bank", services.economy.format(balance)).build());
        services.messages.sendRaw(source, "faction.info.relation", Placeholders.of("relation", relation).build());
        if (!faction.getDescription().isEmpty()) {
            services.messages.sendRaw(source, "faction.info.description",
                    Placeholders.of("description", faction.getDescription()).build());
        }
        if (!faction.getMotd().isEmpty()) {
            services.messages.sendRaw(source, "faction.info.motd",
                    Placeholders.of("motd", faction.getMotd()).build());
        }
    }

    private void list(final Invocation inv) {
        final List<Faction> factions = new ArrayList<>(services.factions.getAll());
        factions.sort(Comparator.comparingDouble((Faction faction) ->
                services.power.getPower(faction.getId())).reversed());
        final int page = Math.max(1, intArg(inv, 0, 1));
        final int pageSize = 10;
        final int pages = Math.max(1, (factions.size() + pageSize - 1) / pageSize);
        services.messages.sendRaw(inv.source, "faction.list.header",
                Placeholders.of("page", String.valueOf(page), "pages", String.valueOf(pages)).build());
        final int start = (page - 1) * pageSize;
        for (int i = start; i < Math.min(factions.size(), start + pageSize); i++) {
            final Faction faction = factions.get(i);
            services.messages.sendRaw(inv.source, "faction.list.line", Placeholders.of(
                    "rank", String.valueOf(i + 1),
                    "faction", faction.getName(),
                    "members", String.valueOf(services.factions.getMembers(faction.getId()).size()),
                    "online", String.valueOf(services.factions.getOnlineMembers(faction.getId())),
                    "power", format(services.power.getPower(faction.getId())),
                    "claims", String.valueOf(services.claims.getClaimCount(faction.getId()))).build());
        }
    }

    private void members(final Invocation inv) {
        final Optional<Faction> faction = services.factions.getByPlayer(inv.player.getId());
        if (!faction.isPresent()) {
            services.messages.send(inv.source, "result.no_faction");
            return;
        }
        services.messages.sendRaw(inv.source, "faction.members.header",
                Placeholders.of("faction", faction.get().getName()).build());
        final List<FactionMember> members = services.factions.getMembers(faction.get().getId());
        members.sort(Comparator.comparing(FactionMember::getRole).reversed());
        for (final FactionMember member : members) {
            final boolean online = services.platform.getPlayer(member.getPlayerId())
                    .map(PlatformPlayer::isOnline).orElse(false);
            services.messages.sendRaw(inv.source, "faction.members.line", Placeholders.of(
                    "player", member.getLastKnownName().isEmpty()
                            ? member.getPlayerId().toString().substring(0, 8)
                            : member.getLastKnownName(),
                    "role", member.getRole().name(),
                    "online", online ? "\u00a7a\u2714" : "\u00a77\u2718",
                    "power", format(member.getPower())).build());
        }
    }

    private void claim(final Invocation inv, final int radius) {
        final ChunkKey center = inv.player.getLocation().toChunkKey();
        final int r = Math.max(0, Math.min(radius, services.settings.getClaims().getAutoClaimMax()));
        services.executor.execute(() -> {
            int claimed = 0;
            OperationResult failure = OperationResult.SUCCESS;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    final ActionResult<Claim> result = services.claims.claim(inv.player,
                            center.relative(dx, dz)).join();
                    if (result.isSuccess()) {
                        claimed++;
                    } else {
                        failure = result.getResult();
                    }
                }
            }
            final int total = claimed;
            final OperationResult lastFailure = failure;
            services.platform.runSync(() -> {
                if (total > 0) {
                    services.messages.send(inv.source, "claim.success", Placeholders.of(
                            "amount", String.valueOf(total)).build());
                    services.quests.track(inv.player, me.lotusfx.hyperfactions.api.model.ObjectiveType.CLAIM_CHUNK,
                            "*", total);
                } else {
                    services.messages.send(inv.source, resultKey(lastFailure));
                }
            });
        });
    }

    private void unclaim(final Invocation inv) {
        final ChunkKey key = inv.player.getLocation().toChunkKey();
        services.claims.unclaim(inv.player, key).thenAccept(result ->
                services.platform.runSync(() -> successOr(inv.source, result, "claim.unclaimed")));
    }

    private void unclaimAll(final Invocation inv) {
        services.claims.unclaimAll(inv.player).thenAccept(result ->
                services.platform.runSync(() -> {
                    if (result.isSuccess()) {
                        services.messages.send(inv.source, "claim.unclaimed-all",
                                Placeholders.of("amount", String.valueOf(result.getValue())).build());
                    } else {
                        services.messages.send(inv.source, resultKey(result.getResult()));
                    }
                }));
    }

    private void map(final Invocation inv) {
        services.claims.sendMap(inv.player);
    }

    private void power(final Invocation inv) {
        final Optional<Faction> faction = inv.args.length > 0
                ? services.factions.getByName(inv.args[0])
                : services.factions.getByPlayer(inv.player == null ? new UUID(0, 0) : inv.player.getId());
        if (!faction.isPresent()) {
            services.messages.send(inv.source, "result.no_faction");
            return;
        }
        services.messages.send(inv.source, "power.info", Placeholders.of(
                "faction", faction.get().getName(),
                "power", format(services.power.getPower(faction.get().getId())),
                "maxpower", format(services.power.getMaxPower(faction.get().getId())),
                "claims", String.valueOf(services.claims.getClaimCount(faction.get().getId())))
                .build());
    }

    private void sethome(final Invocation inv) {
        final String name = inv.args.length > 0 ? inv.args[0] : "home";
        services.homes.set(inv.player, name, inv.player.getLocation()).thenAccept(result ->
                services.platform.runSync(() -> successOr(inv.source, result, "home.set",
                        Placeholders.of("name", name).build())));
    }

    private void home(final Invocation inv) {
        final String name = inv.args.length > 0 ? inv.args[0] : "home";
        services.homes.teleport(inv.player, name).thenAccept(result ->
                services.platform.runSync(() -> {
                    if (!result.isSuccess()) {
                        services.messages.send(inv.source, resultKey(result.getResult()));
                    }
                }));
    }

    private void delhome(final Invocation inv) {
        services.homes.delete(inv.player, inv.args[0]).thenAccept(result ->
                services.platform.runSync(() -> successOr(inv.source, result, "home.deleted",
                        Placeholders.of("name", inv.args[0]).build())));
    }

    private void homes(final Invocation inv) {
        final Optional<Faction> faction = services.factions.getByPlayer(inv.player.getId());
        if (!faction.isPresent()) {
            services.messages.send(inv.source, "result.no_faction");
            return;
        }
        final List<me.lotusfx.hyperfactions.api.model.FactionHome> homes =
                services.homes.getHomes(faction.get().getId());
        services.messages.sendRaw(inv.source, "home.list.header",
                Placeholders.of("amount", String.valueOf(homes.size())).build());
        for (final me.lotusfx.hyperfactions.api.model.FactionHome home : homes) {
            services.messages.sendRaw(inv.source, "home.list.line", Placeholders.of(
                    "name", home.getName(),
                    "world", home.getLocation().getWorld(),
                    "x", String.valueOf((int) home.getLocation().getX()),
                    "y", String.valueOf((int) home.getLocation().getY()),
                    "z", String.valueOf((int) home.getLocation().getZ())).build());
        }
    }

    private void setwarp(final Invocation inv) {
        final String password = inv.args.length > 1 ? inv.args[1] : null;
        services.warps.set(inv.player, inv.args[0], password).thenAccept(result ->
                services.platform.runSync(() -> successOr(inv.source, result, "warp.set",
                        Placeholders.of("name", inv.args[0]).build())));
    }

    private void warp(final Invocation inv) {
        final String password = inv.args.length > 1 ? inv.args[1] : null;
        services.warps.teleport(inv.player, inv.args[0], password).thenAccept(result ->
                services.platform.runSync(() -> {
                    if (!result.isSuccess()) {
                        services.messages.send(inv.source, resultKey(result.getResult()));
                    }
                }));
    }

    private void delwarp(final Invocation inv) {
        services.warps.delete(inv.player, inv.args[0]).thenAccept(result ->
                services.platform.runSync(() -> successOr(inv.source, result, "warp.deleted",
                        Placeholders.of("name", inv.args[0]).build())));
    }

    private void warps(final Invocation inv) {
        final Optional<Faction> faction = services.factions.getByPlayer(inv.player.getId());
        if (!faction.isPresent()) {
            services.messages.send(inv.source, "result.no_faction");
            return;
        }
        final List<Warp> warps = services.warps.getWarps(faction.get().getId());
        services.messages.sendRaw(inv.source, "warp.list.header",
                Placeholders.of("amount", String.valueOf(warps.size())).build());
        for (final Warp warp : warps) {
            services.messages.sendRaw(inv.source, "warp.list.line",
                    Placeholders.of("name", warp.getName(),
                            "password", warp.isPasswordProtected() ? "yes" : "no").build());
        }
    }

    private void bank(final Invocation inv) {
        withFaction(inv, faction -> services.economy.getBalance(AccountType.FACTION,
                faction.getId().toString()).thenAccept(balance -> services.platform.runSync(() ->
                services.messages.send(inv.source, "bank.balance", Placeholders.of(
                        "faction", faction.getName(),
                        "balance", services.economy.format(balance)).build()))));
    }

    private void deposit(final Invocation inv) {
        final BigDecimal amount = amount(inv);
        if (amount == null) {
            return;
        }
        withFaction(inv, faction -> services.executor.execute(() -> {
            final Money money = Money.of(amount, services.settings.getEconomy().getCurrency());
            final ActionResult<?> withdrawal = services.economy.withdraw(AccountType.PLAYER,
                    inv.player.getId().toString(), money, "bank-deposit", inv.player.getId()).join();
            if (!withdrawal.isSuccess()) {
                services.platform.runSync(() -> services.messages.send(inv.source,
                        resultKey(withdrawal.getResult())));
                return;
            }
            final ActionResult<?> deposit = services.economy.deposit(AccountType.FACTION,
                    faction.getId().toString(), money, "bank-deposit", inv.player.getId()).join();
            if (!deposit.isSuccess()) {
                services.economy.deposit(AccountType.PLAYER, inv.player.getId().toString(), money,
                        "bank-rollback", inv.player.getId());
            }
            services.platform.runSync(() -> {
                if (deposit.isSuccess()) {
                    services.messages.send(inv.source, "bank.deposited",
                            Placeholders.of("amount", services.economy.format(money)).build());
                } else {
                    services.messages.send(inv.source, resultKey(deposit.getResult()));
                }
            });
        }));
    }

    private void withdraw(final Invocation inv) {
        final BigDecimal amount = amount(inv);
        if (amount == null) {
            return;
        }
        if (!services.permissions.hasFactionAction(inv.player, "withdraw")) {
            services.messages.send(inv.source, "result.no_permission");
            return;
        }
        withFaction(inv, faction -> services.executor.execute(() -> {
            final Money money = Money.of(amount, services.settings.getEconomy().getCurrency());
            final ActionResult<?> transfer = services.economy.transfer(AccountType.FACTION,
                    faction.getId().toString(), AccountType.PLAYER, inv.player.getId().toString(),
                    money, "bank-withdraw", inv.player.getId()).join();
            services.platform.runSync(() -> {
                if (transfer.isSuccess()) {
                    services.messages.send(inv.source, "bank.withdrew",
                            Placeholders.of("amount", services.economy.format(money)).build());
                } else {
                    services.messages.send(inv.source, resultKey(transfer.getResult()));
                }
            });
        }));
    }

    private void relation(final Invocation inv, final FactionRelation relation) {
        final Optional<Faction> target = services.factions.getByName(inv.args[0]);
        if (!target.isPresent()) {
            services.messages.send(inv.source, "result.target_not_found");
            return;
        }
        withFaction(inv, faction -> services.factions.setRelation(faction.getId(), inv.player.getId(),
                target.get().getId(), relation).thenAccept(result -> services.platform.runSync(() ->
                successOr(inv.source, result, "relation.set",
                        Placeholders.of("faction", target.get().getName(),
                                "relation", relation.name().toLowerCase(Locale.ROOT)).build()))));
    }

    private void chat(final Invocation inv) {
        final me.lotusfx.hyperfactions.api.model.ChatChannel channel =
                me.lotusfx.hyperfactions.api.model.ChatChannel.parse(inv.args[0], null);
        if (channel == null) {
            services.messages.send(inv.source, "command.usage",
                    Placeholders.of("usage", "/" + rootName + " chat <global|local|faction|ally|truce>").build());
            return;
        }
        services.chat.setChannel(inv.player.getId(), channel);
        services.players.getSettings(inv.player.getId()).thenCompose(settings ->
                services.players.saveSettings(settings.toBuilder().chatChannel(channel).build()));
        services.messages.send(inv.source, "chat.channel", Placeholders.of(
                "channel", channel.name().toLowerCase(Locale.ROOT)).build());
    }

    private void quests(final Invocation inv) {
        services.quests.getProgress(inv.player.getId()).thenAccept(progress -> {
            final Map<String, QuestProgress> byQuest = new LinkedHashMap<>();
            for (final QuestProgress value : progress) {
                byQuest.put(value.getQuestId(), value);
            }
            services.platform.runSync(() -> {
                services.messages.sendRaw(inv.source, "quest.list.header");
                for (final QuestDefinition definition : services.quests.getDefinitions()) {
                    if (!definition.isEnabled()) {
                        continue;
                    }
                    final QuestProgress value = byQuest.get(definition.getId());
                    services.messages.sendRaw(inv.source, "quest.list.line", Placeholders.of(
                            "quest", definition.getName(),
                            "id", definition.getId(),
                            "state", value == null ? "NOT_STARTED" : value.getState().name(),
                            "description", definition.getDescription()).build());
                }
            });
        });
    }

    private void quest(final Invocation inv) {
        if (inv.args.length < 2) {
            services.messages.send(inv.source, "command.usage",
                    Placeholders.of("usage", "/" + rootName + " quest <start|claim> <id>").build());
            return;
        }
        if ("start".equalsIgnoreCase(inv.args[0])) {
            services.quests.start(inv.player, inv.args[1]).thenAccept(result ->
                    services.platform.runSync(() -> successOr(inv.source, result, "quest.started",
                            Placeholders.of("quest", inv.args[1]).build())));
        } else if ("claim".equalsIgnoreCase(inv.args[0])) {
            services.quests.claimRewards(inv.player, inv.args[1]).thenAccept(result ->
                    services.platform.runSync(() -> successOr(inv.source, result, "quest.reward-claimed")));
        } else {
            services.messages.send(inv.source, "command.usage",
                    Placeholders.of("usage", "/" + rootName + " quest <start|claim> <id>").build());
        }
    }

    private void upgrades(final Invocation inv) {
        final Optional<Faction> faction = services.factions.getByPlayer(inv.player.getId());
        if (!faction.isPresent()) {
            services.messages.send(inv.source, "result.no_faction");
            return;
        }
        services.messages.sendRaw(inv.source, "upgrade.list.header");
        for (final UpgradeDefinition definition : services.upgrades.getDefinitions()) {
            services.messages.sendRaw(inv.source, "upgrade.list.line", Placeholders.of(
                    "upgrade", definition.getName(),
                    "id", definition.getId(),
                    "level", String.valueOf(services.upgrades.getLevel(faction.get().getId(),
                            definition.getId())),
                    "max", String.valueOf(definition.getMaxLevel()),
                    "description", definition.getDescription()).build());
        }
    }

    private void upgrade(final Invocation inv) {
        services.upgrades.purchase(inv.player, inv.args[0]).thenAccept(result ->
                services.platform.runSync(() -> {
                    if (result.isSuccess()) {
                        final FactionUpgrade upgrade = result.getValue();
                        services.messages.send(inv.source, "upgrade.purchased", Placeholders.of(
                                "upgrade", upgrade.getUpgradeId(),
                                "level", String.valueOf(upgrade.getLevel())).build());
                    } else {
                        services.messages.send(inv.source, resultKey(result.getResult()));
                    }
                }));
    }

    private void war(final Invocation inv) {
        final String action = inv.args[0].toLowerCase(Locale.ROOT);
        if ("list".equals(action)) {
            services.messages.sendRaw(inv.source, "war.list.header");
            for (final me.lotusfx.hyperfactions.api.model.War war : services.wars.getActiveWars()) {
                services.messages.sendRaw(inv.source, "war.list.line", Placeholders.of(
                        "id", war.getId().toString().substring(0, 8),
                        "attacker", services.factions.getById(war.getAttackerId())
                                .map(Faction::getName).orElse("?"),
                        "defender", services.factions.getById(war.getDefenderId())
                                .map(Faction::getName).orElse("?"),
                        "score", war.getAttackerScore() + " - " + war.getDefenderScore()).build());
            }
            return;
        }
        if ("declare".equals(action)) {
            if (inv.args.length < 2) {
                services.messages.send(inv.source, "command.usage",
                        Placeholders.of("usage", "/" + rootName + " war declare <faction>").build());
                return;
            }
            final Optional<Faction> target = services.factions.getByName(inv.args[1]);
            if (!target.isPresent()) {
                services.messages.send(inv.source, "result.target_not_found");
                return;
            }
            services.wars.declare(inv.player, target.get().getId()).thenAccept(result ->
                    services.platform.runSync(() -> successOr(inv.source, result, "war.declared",
                            Placeholders.of("faction", target.get().getName()).build())));
            return;
        }
        if ("end".equals(action)) {
            if (!inv.source.hasPermission("hyperfactions.admin")) {
                services.messages.send(inv.source, "result.no_permission");
                return;
            }
            if (inv.args.length < 2) {
                return;
            }
            try {
                final UUID warId = UUID.fromString(inv.args[1]);
                services.wars.end(warId, null).thenAccept(result ->
                        services.platform.runSync(() -> successOr(inv.source, result, "war.ended", Collections.<String, String>emptyMap())));
            } catch (IllegalArgumentException exception) {
                services.messages.send(inv.source, "result.target_not_found");
            }
            return;
        }
        services.messages.send(inv.source, "command.usage",
                Placeholders.of("usage", "/" + rootName + " war <declare|list|end> [value]").build());
    }

    private void siege(final Invocation inv) {
        final ChunkKey key = inv.player.getLocation().toChunkKey();
        final Optional<Siege> current = services.wars.getSiegeAt(key);
        if (current.isPresent()) {
            services.messages.send(inv.source, "siege.info", Placeholders.of(
                    "progress", String.format(Locale.ROOT, "%.1f", current.get().getProgress())).build());
            return;
        }
        services.wars.startSiege(inv.player, key).thenAccept(result -> {
                final Map<String, String> emptyMap = Collections.<String, String>emptyMap();
                services.platform.runSync(() -> successOr(inv.source, result, "siege.started", emptyMap));
            });
    }

    private void shield(final Invocation inv) {
        final Optional<Faction> faction = services.factions.getByPlayer(inv.player.getId());
        if (!faction.isPresent()) {
            services.messages.send(inv.source, "result.no_faction");
            return;
        }
        if (inv.args.length == 0 || !"buy".equalsIgnoreCase(inv.args[0])) {
            if (services.shields.hasShield(faction.get().getId())) {
                final long seconds = Duration.between(Instant.now(), faction.get().getShieldUntil()).getSeconds();
                services.messages.send(inv.source, "shield.active", Placeholders.of(
                        "time", formatDuration(seconds)).build());
            } else {
                services.messages.send(inv.source, "shield.inactive");
            }
            return;
        }
        final Money cost = Money.of(services.settings.getShields().getPurchaseCost(),
                services.settings.getEconomy().getCurrency());
        services.executor.execute(() -> {
            final ActionResult<?> payment = services.economy.withdraw(AccountType.FACTION,
                    faction.get().getId().toString(), cost, "shield", inv.player.getId()).join();
            if (!payment.isSuccess()) {
                services.platform.runSync(() -> services.messages.send(inv.source,
                        resultKey(payment.getResult())));
                return;
            }
            final ActionResult<Void> activation = services.shields.activate(inv.player,
                    faction.get().getId(), services.settings.getShields().getPurchaseHours() * 3600L).join();
            services.platform.runSync(() -> successOr(inv.source, activation, "shield.activated", Collections.<String, String>emptyMap()));
        });
    }

    private void top(final Invocation inv) {
        final String type = inv.args.length > 0 ? inv.args[0] : "power";
        services.leaderboards.top(type, 10).thenAccept(entries -> services.platform.runSync(() -> {
            services.messages.sendRaw(inv.source, "leaderboard.header",
                    Placeholders.of("type", type).build());
            for (final LeaderboardEntry entry : entries) {
                services.messages.sendRaw(inv.source, "leaderboard.line", Placeholders.of(
                        "rank", String.valueOf(entry.getRank()),
                        "faction", entry.getName(),
                        "value", format(entry.getValue())).build());
            }
        }));
    }

    private void language(final Invocation inv) {
        final String code = inv.args[0];
        if (!services.languages.hasLanguage(code)) {
            services.messages.send(inv.source, "language.unknown",
                    Placeholders.of("language", code).build());
            return;
        }
        services.players.setLanguage(inv.player.getId(), code).thenRun(() -> services.platform.runSync(() ->
                inv.source.sendMessage(services.messages.formatFor(code, "language.set",
                        Placeholders.of("language", code).build()))));
    }

    private void gui(final Invocation inv) {
        final String menu = inv.args.length > 0 ? inv.args[0] : services.settings.getGui().getDefaultMenu();
        if (!services.gui.getMenuIds().contains(menu)) {
            services.messages.send(inv.source, "gui.unknown", Placeholders.of("menu", menu).build());
            return;
        }
        services.gui.open(inv.player, menu);
    }

    private void chest(final Invocation inv) {
        withFaction(inv, faction -> services.storage.chests().find(faction.getId()).thenAccept(chest -> {
            services.platform.runSync(() -> {
                if (!chest.isPresent()) {
                    services.messages.send(inv.source, "chest.empty");
                    return;
                }
                services.messages.send(inv.source, "chest.contents", Placeholders.of(
                        "slots", String.valueOf(chest.get().getItems().size()),
                        "size", String.valueOf(chest.get().getSize())).build());
                chest.get().getItems().forEach((slot, item) -> services.messages.sendRaw(inv.source,
                        "chest.line", Placeholders.of("slot", String.valueOf(slot + 1),
                                "material", item.getMaterial(),
                                "amount", String.valueOf(item.getAmount())).build()));
            });
        }));
    }

    private void admin(final Invocation inv) {
        if (!inv.source.hasPermission("hyperfactions.admin")) {
            services.messages.send(inv.source, "command.no-permission");
            return;
        }
        final String action = inv.args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "reload":
                services.reloadAction.run();
                services.messages.send(inv.source, "admin.reloaded");
                break;
            case "save":
                services.saveAction.run();
                services.messages.send(inv.source, "admin.saved");
                break;
            case "version":
                services.messages.send(inv.source, "admin.version",
                        Placeholders.of("version", services.version).build());
                break;
            case "faction":
                if (inv.args.length >= 3 && "delete".equalsIgnoreCase(inv.args[1])) {
                    final Optional<Faction> faction = services.factions.getByName(inv.args[2]);
                    if (!faction.isPresent()) {
                        services.messages.send(inv.source, "result.target_not_found");
                        return;
                    }
                    services.factions.disband(faction.get().getId(), faction.get().getLeaderId())
                            .thenAccept(result -> services.platform.runSync(() ->
                                    successOr(inv.source, result, "admin.faction-deleted",
                                            Placeholders.of("faction", faction.get().getName()).build())));
                } else {
                    services.messages.send(inv.source, "command.usage",
                            Placeholders.of("usage", "/" + rootName
                                    + " admin faction delete <faction>").build());
                }
                break;
            default:
                services.messages.send(inv.source, "command.usage",
                        Placeholders.of("usage", "/" + rootName
                                + " admin <reload|save|version|faction> ...").build());
                break;
        }
    }

    private void withFaction(final Invocation inv, final java.util.function.Consumer<Faction> action) {
        final Optional<Faction> faction = services.factions.getByPlayer(inv.player.getId());
        if (!faction.isPresent()) {
            services.messages.send(inv.source, "result.no_faction");
            return;
        }
        action.accept(faction.get());
    }

    private void successOr(final CommandSource source, final ActionResult<?> result,
                           final String successKey, final Map<String, String> placeholders) {
        if (result == null) {
            services.messages.send(source, "result.error");
        } else if (result.isSuccess()) {
            if (successKey != null) {
                services.messages.send(source, successKey, placeholders);
            }
        } else {
            services.messages.send(source, resultKey(result.getResult()));
        }
    }

    private void successOr(final CommandSource source, final ActionResult<?> result,
                           final String successKey) {
        successOr(source, result, successKey, Collections.<String, String>emptyMap());
    }

    private String resultKey(final OperationResult result) {
        return "result." + result.name().toLowerCase(Locale.ROOT);
    }

    private BigDecimal amount(final Invocation inv) {
        try {
            final BigDecimal value = new BigDecimal(inv.args[0].replace(",", ""));
            if (value.signum() <= 0) {
                services.messages.send(inv.source, "command.invalid-amount");
                return null;
            }
            return value;
        } catch (NumberFormatException exception) {
            services.messages.send(inv.source, "command.invalid-amount");
            return null;
        }
    }

    private int intArg(final Invocation inv, final int index, final int fallback) {
        if (inv.args.length <= index) {
            return fallback;
        }
        try {
            return Integer.parseInt(inv.args[index]);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private UUID resolvePlayer(final String name) {
        final Optional<PlatformPlayer> online = services.platform.getPlayer(name);
        if (online.isPresent()) {
            return online.get().getId();
        }
        for (final FactionMember member : services.factions.getAllMembers()) {
            if (member.getLastKnownName().equalsIgnoreCase(name)) {
                return member.getPlayerId();
            }
        }
        return null;
    }

    private static String join(final String[] args, final int start) {
        final StringBuilder builder = new StringBuilder();
        for (int i = start; i < args.length; i++) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(args[i]);
        }
        return builder.toString();
    }

    private static boolean parseBoolean(final String value, final boolean fallback) {
        if (value == null) {
            return fallback;
        }
        if ("on".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value)
                || "yes".equalsIgnoreCase(value)) {
            return true;
        }
        if ("off".equalsIgnoreCase(value) || "false".equalsIgnoreCase(value)
                || "no".equalsIgnoreCase(value)) {
            return false;
        }
        return fallback;
    }

    private static String format(final double value) {
        return new java.text.DecimalFormat("0.##").format(value);
    }

    private static String formatDuration(final long seconds) {
        if (seconds <= 0) {
            return "0s";
        }
        final long hours = seconds / 3600;
        final long minutes = (seconds % 3600) / 60;
        final long secs = seconds % 60;
        final StringBuilder builder = new StringBuilder();
        if (hours > 0) {
            builder.append(hours).append('h');
        }
        if (minutes > 0) {
            builder.append(minutes).append('m');
        }
        if (hours == 0 && minutes == 0) {
            builder.append(secs).append('s');
        }
        return builder.toString();
    }

    private static final class Entry {
        private final String id;
        private final String permission;
        private final String usage;
        private final int minArgs;
        private final int maxArgs;
        private final boolean playerOnly;
        private final List<String> aliases;

        private Entry(final String id, final String permission, final String usage, final int minArgs,
                      final int maxArgs, final boolean playerOnly, final List<String> aliases) {
            this.id = id;
            this.permission = permission;
            this.usage = usage;
            this.minArgs = minArgs;
            this.maxArgs = maxArgs;
            this.playerOnly = playerOnly;
            this.aliases = Collections.unmodifiableList(new ArrayList<>(aliases));
        }
    }

    private static final class Invocation {
        private final CommandSource source;
        private final PlatformPlayer player;
        private final Entry entry;
        private final String[] args;

        private Invocation(final CommandSource source, final PlatformPlayer player,
                           final Entry entry, final String[] args) {
            this.source = source;
            this.player = player;
            this.entry = entry;
            this.args = args;
        }
    }
}

package me.lotusfx.hyperfactions.core.gui;

import me.lotusfx.hyperfactions.api.menu.MenuAction;
import me.lotusfx.hyperfactions.api.menu.MenuActionType;
import me.lotusfx.hyperfactions.api.menu.MenuClick;
import me.lotusfx.hyperfactions.api.menu.MenuItemView;
import me.lotusfx.hyperfactions.api.menu.MenuPlatform;
import me.lotusfx.hyperfactions.api.menu.MenuView;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.GuiService;
import me.lotusfx.hyperfactions.api.service.PlaceholderService;
import me.lotusfx.hyperfactions.core.config.Settings;
import me.lotusfx.hyperfactions.core.config.YamlConfig;
import me.lotusfx.hyperfactions.core.text.LanguageManager;
import me.lotusfx.hyperfactions.core.util.ResourceFiles;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Data-driven menu engine. Menus are rendered to platform-neutral snapshots; the platform
 * adapter only turns snapshots into native inventories and routes clicks back.
 */
public final class GuiServiceImpl implements GuiService {
    private final Platform platform;
    private final PlaceholderService placeholders;
    private final LanguageManager languages;
    private final Executor executor;
    private final Logger logger;
    private volatile Settings.Gui settings;
    private final Map<String, MenuDefinition> menus = new ConcurrentHashMap<>();
    private final Map<UUID, OpenMenu> openMenus = new ConcurrentHashMap<>();
    private volatile MenuPlatform menuPlatform;

    public GuiServiceImpl(final Platform platform, final PlaceholderService placeholders,
                          final LanguageManager languages, final Settings settings,
                          final Executor executor, final Logger logger) {
        this.platform = platform;
        this.placeholders = placeholders;
        this.languages = languages;
        this.settings = settings.getGui();
        this.executor = executor;
        this.logger = logger;
        loadMenus(platform.getDataDirectory());
    }

    public void reload(final Settings settings, final Path dataDirectory) {
        this.settings = settings.getGui();
        loadMenus(dataDirectory);
    }

    private void loadMenus(final Path dataDirectory) {
        menus.clear();
        for (final Path file : ResourceFiles.yamlFiles(dataDirectory.resolve("menus"), logger)) {
            try {
                final MenuDefinition definition = read(YamlConfig.load(file), file.getFileName().toString());
                if (definition != null) {
                    menus.put(definition.id, definition);
                }
            } catch (IOException | RuntimeException exception) {
                logger.log(Level.WARNING, "Could not read menu " + file, exception);
            }
        }
        if (menus.isEmpty()) {
            menus.put("main", defaultMain());
            menus.put("faction", defaultFaction());
            menus.put("claims", defaultClaims());
        }
        logger.info("Loaded " + menus.size() + " menus");
    }

    private MenuDefinition read(final YamlConfig config, final String fileName) {
        final String id = config.getString("id", fileName.replace(".yml", ""));
        final List<Entry> entries = new ArrayList<>();
        for (final Object raw : config.getList("items")) {
            if (!(raw instanceof Map)) {
                continue;
            }
            @SuppressWarnings("unchecked")
            final YamlConfig item = new YamlConfig((Map<String, Object>) raw);
            final String material = item.getString("material", "STONE");
            final List<MenuAction> actions = new ArrayList<>();
            for (final Object actionRaw : item.getList("actions")) {
                if (!(actionRaw instanceof Map)) {
                    continue;
                }
                @SuppressWarnings("unchecked")
                final YamlConfig action = new YamlConfig((Map<String, Object>) actionRaw);
                final MenuActionType type;
                try {
                    type = MenuActionType.valueOf(action.getString("type", "COMMAND")
                            .trim().toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException exception) {
                    continue;
                }
                actions.add(MenuAction.of(type, action.getString("value", "")));
            }
            if (item.has("command")) {
                actions.add(MenuAction.of(MenuActionType.COMMAND, item.getString("command", "")));
            }
            final int slot = item.getInt("slot", -1);
            if (slot < 0) {
                continue;
            }
            entries.add(new Entry(slot, material, item.getString("name", ""),
                    item.getStringList("lore"), item.getBoolean("glowing", false),
                    item.getString("skull-owner", null), actions));
        }
        if (entries.isEmpty()) {
            return null;
        }
        return new MenuDefinition(id, config.getString("title", id), config.getInt("rows", 3),
                entries, config.getBoolean("fill-empty", false));
    }

    private MenuDefinition defaultMain() {
        final List<Entry> entries = new ArrayList<>();
        entries.add(new Entry(10, "PLAYER_HEAD", "<green>%player%</green>",
                Collections.singletonList("<gray>Faction: <white>%hyperfactions_faction%</white></gray>"),
                false, "%player%", Collections.singletonList(MenuAction.of(MenuActionType.OPEN, "faction"))));
        entries.add(new Entry(12, "GRASS_BLOCK", "<green>Territory</green>",
                Collections.singletonList("<gray>Claims: <white>%hyperfactions_claims%</white></gray>"),
                false, null, Collections.singletonList(MenuAction.of(MenuActionType.OPEN, "claims"))));
        entries.add(new Entry(14, "WRITABLE_BOOK", "<gold>Quests</gold>",
                Collections.singletonList("<gray>View faction quests</gray>"),
                false, null, Collections.singletonList(MenuAction.of(MenuActionType.COMMAND, "f quests"))));
        entries.add(new Entry(16, "EXPERIENCE_BOTTLE", "<aqua>Upgrades</aqua>",
                Collections.singletonList("<gray>Spend faction money</gray>"),
                false, null, Collections.singletonList(MenuAction.of(MenuActionType.COMMAND, "f upgrades"))));
        entries.add(new Entry(22, "BARRIER", "<red>Close</red>",
                Collections.<String>emptyList(), false, null,
                Collections.singletonList(MenuAction.of(MenuActionType.CLOSE))));
        return new MenuDefinition("main", "<gold>Hyper Factions</gold>", 3, entries, true);
    }

    private MenuDefinition defaultFaction() {
        final List<Entry> entries = new ArrayList<>();
        entries.add(new Entry(4, "NAME_TAG", "<green>Information</green>",
                Collections.singletonList("<gray>Show faction information</gray>"),
                false, null, Collections.singletonList(MenuAction.of(MenuActionType.COMMAND, "f show"))));
        entries.add(new Entry(11, "PLAYER_HEAD", "<aqua>Members</aqua>",
                Collections.singletonList("<gray>Online: <white>%hyperfactions_online%</white></gray>"),
                false, null, Collections.singletonList(MenuAction.of(MenuActionType.COMMAND, "f members"))));
        entries.add(new Entry(13, "GOLD_INGOT", "<gold>Bank</gold>",
                Collections.singletonList("<gray>Deposit or withdraw</gray>"),
                false, null, Collections.singletonList(MenuAction.of(MenuActionType.COMMAND, "f bank"))));
        entries.add(new Entry(15, "ENDER_PEARL", "<light_purple>Warps</light_purple>",
                Collections.singletonList("<gray>Faction teleports</gray>"),
                false, null, Collections.singletonList(MenuAction.of(MenuActionType.COMMAND, "f warps"))));
        entries.add(new Entry(22, "ARROW", "<yellow>Back</yellow>",
                Collections.<String>emptyList(), false, null,
                Collections.singletonList(MenuAction.of(MenuActionType.BACK))));
        return new MenuDefinition("faction", "<dark_green>Faction</dark_green>", 3, entries, true);
    }

    private MenuDefinition defaultClaims() {
        final List<Entry> entries = new ArrayList<>();
        entries.add(new Entry(10, "GRASS_BLOCK", "<green>Claim chunk</green>",
                Collections.singletonList("<gray>Claim the chunk you stand in</gray>"),
                false, null, Collections.singletonList(MenuAction.of(MenuActionType.COMMAND, "f claim"))));
        entries.add(new Entry(12, "MAP", "<gold>Map</gold>",
                Collections.singletonList("<gray>Show nearby territory</gray>"),
                false, null, Collections.singletonList(MenuAction.of(MenuActionType.COMMAND, "f map"))));
        entries.add(new Entry(14, "IRON_SHOVEL", "<red>Unclaim</red>",
                Collections.singletonList("<gray>Release this chunk</gray>"),
                false, null, Collections.singletonList(MenuAction.of(MenuActionType.COMMAND, "f unclaim"))));
        entries.add(new Entry(22, "ARROW", "<yellow>Back</yellow>",
                Collections.<String>emptyList(), false, null,
                Collections.singletonList(MenuAction.of(MenuActionType.BACK))));
        return new MenuDefinition("claims", "<dark_green>Territory</dark_green>", 3, entries, true);
    }

    @Override
    public void setMenuPlatform(final MenuPlatform platform) {
        this.menuPlatform = platform;
    }

    @Override
    public void open(final PlatformPlayer player, final String menuId) {
        open(player, menuId, Collections.<String, String>emptyMap());
    }

    @Override
    public void open(final PlatformPlayer player, final String menuId,
                     final Map<String, String> arguments) {
        if (menuPlatform == null) {
            logger.warning("Menu platform is not registered yet");
            return;
        }
        final MenuDefinition definition = menus.get(menuId);
        if (definition == null) {
            return;
        }
        final OpenMenu previous = openMenus.get(player.getId());
        final Map<String, String> args = new LinkedHashMap<>(arguments);
        if (previous != null && !previous.menuId.equals(menuId)) {
            final LinkedList<OpenMenu> history = previous.history;
            history.addLast(previous.withoutHistory());
            if (history.size() > 16) {
                history.removeFirst();
            }
            args.put("__history", "1");
            openMenus.put(player.getId(), new OpenMenu(menuId, args, history));
        } else if (previous == null) {
            openMenus.put(player.getId(), new OpenMenu(menuId, args, new LinkedList<OpenMenu>()));
        } else {
            openMenus.put(player.getId(), new OpenMenu(menuId, args, previous.history));
        }
        menuPlatform.open(player, build(player, definition, args),
                click -> handleClick(click));
    }

    private MenuView build(final PlatformPlayer player, final MenuDefinition definition,
                           final Map<String, String> arguments) {
        final List<MenuItemView> items = new ArrayList<>();
        for (final Entry entry : definition.entries) {
            final String name = render(player, entry.name, arguments);
            final List<String> lore = new ArrayList<>();
            for (final String line : entry.lore) {
                lore.add(render(player, line, arguments));
            }
            MenuItemView.Builder builder = MenuItemView.builder(entry.slot, entry.material)
                    .displayName(name)
                    .lore(lore)
                    .glowing(entry.glowing)
                    .actions(entry.actions);
            if (entry.skullOwner != null) {
                builder = builder.skullOwner(renderPlain(player, entry.skullOwner, arguments));
            }
            items.add(builder.build());
        }
        if (definition.fillEmpty) {
            for (int slot = 0; slot < definition.rows * 9; slot++) {
                boolean occupied = false;
                for (final MenuItemView item : items) {
                    if (item.getSlot() == slot) {
                        occupied = true;
                        break;
                    }
                }
                if (!occupied) {
                    items.add(MenuItemView.builder(slot, "GRAY_STAINED_GLASS_PANE")
                            .displayName(" ").build());
                }
            }
        }
        return new MenuView(definition.id, render(player, definition.title, arguments),
                definition.rows, items);
    }

    @Override
    public void close(final PlatformPlayer player) {
        openMenus.remove(player.getId());
        if (menuPlatform != null) {
            menuPlatform.close(player);
        }
    }

    @Override
    public void handleClick(final MenuClick click) {
        final OpenMenu open = openMenus.get(click.getPlayer().getId());
        if (open == null) {
            return;
        }
        final MenuDefinition definition = menus.get(open.menuId);
        if (definition == null) {
            return;
        }
        for (final Entry entry : definition.entries) {
            if (entry.slot != click.getSlot()) {
                continue;
            }
            for (final MenuAction action : entry.actions) {
                execute(click.getPlayer(), open, action);
            }
            return;
        }
    }

    private void execute(final PlatformPlayer player, final OpenMenu open, final MenuAction action) {
        final String value = placeholders.resolve(player, replace(player, action.getValue(), open.arguments));
        switch (action.getType()) {
            case COMMAND:
                platform.runSync(() -> player.performCommand(value));
                break;
            case CONSOLE:
                platform.dispatchConsoleCommand(value);
                break;
            case MESSAGE:
                player.sendMessage(languages.getRenderer().render(value));
                break;
            case OPEN:
                open(player, value);
                break;
            case CLOSE:
                close(player);
                break;
            case BACK:
                if (!open.history.isEmpty()) {
                    final OpenMenu back = open.history.removeLast();
                    openMenus.put(player.getId(), back);
                    final MenuDefinition definition = menus.get(back.menuId);
                    if (definition != null && menuPlatform != null) {
                        menuPlatform.open(player, build(player, definition, back.arguments),
                                click -> handleClick(click));
                    }
                } else {
                    close(player);
                }
                break;
            case REFRESH:
                open(player, open.menuId, open.arguments);
                break;
            case SOUND:
                player.playSound(value, 1.0F, 1.0F);
                break;
            case NEXT:
            case PREVIOUS:
            case PAY:
            case GIVE:
                break;
            default:
                break;
        }
    }

    @Override
    public CompletableFuture<Void> reloadMenus() {
        return CompletableFuture.runAsync(() -> loadMenus(platform.getDataDirectory()), executor);
    }

    @Override
    public Set<String> getMenuIds() {
        return Collections.unmodifiableSet(menus.keySet());
    }

    private String render(final PlatformPlayer player, final String input,
                          final Map<String, String> arguments) {
        final String replaced = placeholders.resolve(player, replace(player, input, arguments));
        return languages.getRenderer().render(replaced);
    }

    private String renderPlain(final PlatformPlayer player, final String input,
                               final Map<String, String> arguments) {
        return placeholders.resolve(player, replace(player, input, arguments))
                .replaceAll("[<>&]", "");
    }

    private String replace(final PlatformPlayer player, final String input,
                           final Map<String, String> arguments) {
        String result = input
                .replace("%player%", player.getName())
                .replace("%displayname%", player.getDisplayName());
        for (final Map.Entry<String, String> entry : arguments.entrySet()) {
            result = result.replace('%' + entry.getKey() + '%', entry.getValue())
                    .replace('{' + entry.getKey() + '}', entry.getValue());
        }
        return result;
    }

    private static final class MenuDefinition {
        private final String id;
        private final String title;
        private final int rows;
        private final List<Entry> entries;
        private final boolean fillEmpty;

        private MenuDefinition(final String id, final String title, final int rows,
                               final List<Entry> entries, final boolean fillEmpty) {
            this.id = id;
            this.title = title;
            this.rows = Math.max(1, Math.min(6, rows));
            this.entries = Collections.unmodifiableList(new ArrayList<>(entries));
            this.fillEmpty = fillEmpty;
        }
    }

    private static final class Entry {
        private final int slot;
        private final String material;
        private final String name;
        private final List<String> lore;
        private final boolean glowing;
        private final String skullOwner;
        private final List<MenuAction> actions;

        private Entry(final int slot, final String material, final String name,
                      final List<String> lore, final boolean glowing, final String skullOwner,
                      final List<MenuAction> actions) {
            this.slot = slot;
            this.material = material;
            this.name = name;
            this.lore = Collections.unmodifiableList(new ArrayList<>(lore));
            this.glowing = glowing;
            this.skullOwner = skullOwner;
            this.actions = Collections.unmodifiableList(new ArrayList<>(actions));
        }
    }

    private static final class OpenMenu {
        private final String menuId;
        private final Map<String, String> arguments;
        private final LinkedList<OpenMenu> history;

        private OpenMenu(final String menuId, final Map<String, String> arguments,
                         final LinkedList<OpenMenu> history) {
            this.menuId = menuId;
            this.arguments = new HashMap<>(arguments);
            this.arguments.remove("__history");
            this.history = history;
        }

        private OpenMenu withoutHistory() {
            return new OpenMenu(menuId, arguments, new LinkedList<OpenMenu>());
        }
    }
}

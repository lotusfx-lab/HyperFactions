package me.lotusfx.hyperfactions.api.service;

import me.lotusfx.hyperfactions.api.menu.MenuClick;
import me.lotusfx.hyperfactions.api.menu.MenuPlatform;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Data-driven menu service. The core builds menu snapshots; the platform adapter renders
 * and routes clicks.
 */
public interface GuiService {
    void setMenuPlatform(MenuPlatform platform);

    void open(PlatformPlayer player, String menuId);

    void open(PlatformPlayer player, String menuId, Map<String, String> arguments);

    void close(PlatformPlayer player);

    void handleClick(MenuClick click);

    CompletableFuture<Void> reloadMenus();

    Set<String> getMenuIds();
}

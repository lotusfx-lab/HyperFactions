package me.lotusfx.hyperfactions.api.menu;

import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;

/**
 * Platform implementation for opening, refreshing and closing native inventories.
 */
public interface MenuPlatform {
    void open(PlatformPlayer player, MenuView view, MenuClickHandler handler);

    void refresh(PlatformPlayer player, MenuView view);

    void close(PlatformPlayer player);

    interface MenuClickHandler {
        void onClick(MenuClick click);
    }
}

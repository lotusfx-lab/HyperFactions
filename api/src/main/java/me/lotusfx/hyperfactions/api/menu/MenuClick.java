package me.lotusfx.hyperfactions.api.menu;

import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;

import java.util.Objects;

/**
 * A click routed from a platform inventory to the core.
 */
public final class MenuClick {
    private final PlatformPlayer player;
    private final String menuId;
    private final int slot;
    private final ClickType clickType;

    public MenuClick(final PlatformPlayer player, final String menuId, final int slot,
                     final ClickType clickType) {
        this.player = Objects.requireNonNull(player, "player");
        this.menuId = Objects.requireNonNull(menuId, "menuId");
        this.slot = slot;
        this.clickType = Objects.requireNonNull(clickType, "clickType");
    }

    public PlatformPlayer getPlayer() {
        return player;
    }

    public String getMenuId() {
        return menuId;
    }

    public int getSlot() {
        return slot;
    }

    public ClickType getClickType() {
        return clickType;
    }

    public enum ClickType {
        LEFT,
        RIGHT,
        SHIFT_LEFT,
        SHIFT_RIGHT,
        MIDDLE,
        NUMBER_KEY,
        DROP,
        UNKNOWN
    }
}

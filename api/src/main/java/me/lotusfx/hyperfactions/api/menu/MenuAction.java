package me.lotusfx.hyperfactions.api.menu;

import java.util.Objects;

/**
 * Declarative action attached to a menu item. The core parses and permission-checks the
 * action; adapters only route clicks.
 */
public final class MenuAction {
    private final MenuActionType type;
    private final String value;

    public MenuAction(final MenuActionType type, final String value) {
        this.type = Objects.requireNonNull(type, "type");
        this.value = value == null ? "" : value;
    }

    public static MenuAction of(final MenuActionType type) {
        return new MenuAction(type, "");
    }

    public static MenuAction of(final MenuActionType type, final String value) {
        return new MenuAction(type, value);
    }

    public MenuActionType getType() {
        return type;
    }

    public String getValue() {
        return value;
    }
}

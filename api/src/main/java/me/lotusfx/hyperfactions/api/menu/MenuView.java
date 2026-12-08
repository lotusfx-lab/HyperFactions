package me.lotusfx.hyperfactions.api.menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable menu snapshot rendered by a platform adapter.
 */
public final class MenuView {
    private final String id;
    private final String title;
    private final int rows;
    private final List<MenuItemView> items;

    public MenuView(final String id, final String title, final int rows,
                    final List<MenuItemView> items) {
        this.id = Objects.requireNonNull(id, "id");
        this.title = Objects.requireNonNull(title, "title");
        if (rows < 1 || rows > 6) {
            throw new IllegalArgumentException("menu rows must be between 1 and 6");
        }
        this.rows = rows;
        this.items = Collections.unmodifiableList(new ArrayList<>(items));
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public int getRows() {
        return rows;
    }

    public int getSize() {
        return rows * 9;
    }

    public List<MenuItemView> getItems() {
        return items;
    }
}

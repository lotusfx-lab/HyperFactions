package me.lotusfx.hyperfactions.api.menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * One rendered menu item.
 */
public final class MenuItemView {
    private final int slot;
    private final String material;
    private final int amount;
    private final String displayName;
    private final List<String> lore;
    private final Map<String, Integer> enchantments;
    private final String skullOwner;
    private final boolean glowing;
    private final Integer customModelData;
    private final List<MenuAction> actions;

    private MenuItemView(final Builder builder) {
        this.slot = builder.slot;
        this.material = Objects.requireNonNull(builder.material, "material");
        this.amount = builder.amount;
        this.displayName = builder.displayName == null ? "" : builder.displayName;
        this.lore = Collections.unmodifiableList(new ArrayList<>(builder.lore));
        this.enchantments = Collections.unmodifiableMap(new LinkedHashMap<>(builder.enchantments));
        this.skullOwner = builder.skullOwner;
        this.glowing = builder.glowing;
        this.customModelData = builder.customModelData;
        this.actions = Collections.unmodifiableList(new ArrayList<>(builder.actions));
    }

    public static Builder builder(final int slot, final String material) {
        return new Builder().slot(slot).material(material);
    }

    public int getSlot() {
        return slot;
    }

    public String getMaterial() {
        return material;
    }

    public int getAmount() {
        return amount;
    }

    public String getDisplayName() {
        return displayName;
    }

    public List<String> getLore() {
        return lore;
    }

    public Map<String, Integer> getEnchantments() {
        return enchantments;
    }

    public String getSkullOwner() {
        return skullOwner;
    }

    public boolean isGlowing() {
        return glowing;
    }

    public Integer getCustomModelData() {
        return customModelData;
    }

    public List<MenuAction> getActions() {
        return actions;
    }

    public static final class Builder {
        private int slot;
        private String material;
        private int amount = 1;
        private String displayName = "";
        private List<String> lore = new ArrayList<>();
        private Map<String, Integer> enchantments = new LinkedHashMap<>();
        private String skullOwner;
        private boolean glowing;
        private Integer customModelData;
        private List<MenuAction> actions = new ArrayList<>();

        public Builder slot(final int value) {
            this.slot = value;
            return this;
        }

        public Builder material(final String value) {
            this.material = value;
            return this;
        }

        public Builder amount(final int value) {
            this.amount = Math.max(1, value);
            return this;
        }

        public Builder displayName(final String value) {
            this.displayName = value;
            return this;
        }

        public Builder lore(final List<String> value) {
            this.lore = new ArrayList<>(value);
            return this;
        }

        public Builder enchantments(final Map<String, Integer> value) {
            this.enchantments = new LinkedHashMap<>(value);
            return this;
        }

        public Builder skullOwner(final String value) {
            this.skullOwner = value;
            return this;
        }

        public Builder glowing(final boolean value) {
            this.glowing = value;
            return this;
        }

        public Builder customModelData(final Integer value) {
            this.customModelData = value;
            return this;
        }

        public Builder actions(final List<MenuAction> value) {
            this.actions = new ArrayList<>(value);
            return this;
        }

        public Builder action(final MenuAction value) {
            this.actions.add(value);
            return this;
        }

        public MenuItemView build() {
            return new MenuItemView(this);
        }
    }
}

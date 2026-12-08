package me.lotusfx.hyperfactions.api.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Platform-neutral item snapshot used by faction chests and quest rewards.
 *
 * <p>The platform adapter is responsible for converting this snapshot to/from a native
 * item. {@code nbtBase64} is optional and preserves extra data that the neutral fields do
 * not model.</p>
 */
public final class StoredItem {
    private final String material;
    private final int amount;
    private final String displayName;
    private final List<String> lore;
    private final Map<String, Integer> enchantments;
    private final int damage;
    private final Integer customModelData;
    private final String nbtBase64;

    private StoredItem(final Builder builder) {
        this.material = Objects.requireNonNull(builder.material, "material");
        this.amount = builder.amount;
        this.displayName = builder.displayName == null ? "" : builder.displayName;
        this.lore = Collections.unmodifiableList(new ArrayList<>(builder.lore));
        this.enchantments = Collections.unmodifiableMap(new LinkedHashMap<>(builder.enchantments));
        this.damage = builder.damage;
        this.customModelData = builder.customModelData;
        this.nbtBase64 = builder.nbtBase64;
    }

    public static Builder builder(final String material) {
        return new Builder().material(material);
    }

    public static StoredItem of(final String material, final int amount) {
        return builder(material).amount(amount).build();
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

    public int getDamage() {
        return damage;
    }

    public Integer getCustomModelData() {
        return customModelData;
    }

    public String getNbtBase64() {
        return nbtBase64;
    }

    public Builder toBuilder() {
        return new Builder()
                .material(material)
                .amount(amount)
                .displayName(displayName)
                .lore(lore)
                .enchantments(enchantments)
                .damage(damage)
                .customModelData(customModelData)
                .nbtBase64(nbtBase64);
    }

    public static final class Builder {
        private String material;
        private int amount = 1;
        private String displayName = "";
        private List<String> lore = new ArrayList<>();
        private Map<String, Integer> enchantments = new LinkedHashMap<>();
        private int damage;
        private Integer customModelData;
        private String nbtBase64;

        public Builder material(final String value) {
            this.material = value;
            return this;
        }

        public Builder amount(final int value) {
            this.amount = Math.max(0, value);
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

        public Builder enchantment(final String key, final int level) {
            this.enchantments.put(key, level);
            return this;
        }

        public Builder damage(final int value) {
            this.damage = value;
            return this;
        }

        public Builder customModelData(final Integer value) {
            this.customModelData = value;
            return this;
        }

        public Builder nbtBase64(final String value) {
            this.nbtBase64 = value;
            return this;
        }

        public StoredItem build() {
            return new StoredItem(this);
        }
    }
}

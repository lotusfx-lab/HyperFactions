package me.lotusfx.hyperfactions.api.model;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Shared virtual inventory owned by a faction. Slot indexes are zero-based.
 */
public final class FactionChest {
    private final UUID factionId;
    private final int rows;
    private final Map<Integer, StoredItem> items;
    private final Instant updatedAt;
    private final long version;

    private FactionChest(final Builder builder) {
        this.factionId = Objects.requireNonNull(builder.factionId, "factionId");
        if (builder.rows < 1 || builder.rows > 6) {
            throw new IllegalArgumentException("chest rows must be between 1 and 6");
        }
        this.rows = builder.rows;
        this.items = Collections.unmodifiableMap(new LinkedHashMap<>(builder.items));
        this.updatedAt = builder.updatedAt == null ? Instant.now() : builder.updatedAt;
        this.version = builder.version;
    }

    public static Builder builder() {
        return new Builder();
    }

    public UUID getFactionId() {
        return factionId;
    }

    public int getRows() {
        return rows;
    }

    public int getSize() {
        return rows * 9;
    }

    public Map<Integer, StoredItem> getItems() {
        return items;
    }

    public StoredItem getItem(final int slot) {
        return items.get(slot);
    }

    public Builder toBuilder() {
        return new Builder()
                .factionId(factionId)
                .rows(rows)
                .items(items)
                .updatedAt(updatedAt)
                .version(version);
    }

    public static final class Builder {
        private UUID factionId;
        private int rows = 1;
        private Map<Integer, StoredItem> items = new LinkedHashMap<>();
        private Instant updatedAt = Instant.now();
        private long version;

        public Builder factionId(final UUID value) {
            this.factionId = value;
            return this;
        }

        public Builder rows(final int value) {
            this.rows = value;
            return this;
        }

        public Builder items(final Map<Integer, StoredItem> value) {
            this.items = new LinkedHashMap<>(value);
            return this;
        }

        public Builder item(final int slot, final StoredItem item) {
            if (item == null) {
                this.items.remove(slot);
            } else {
                this.items.put(slot, item);
            }
            return this;
        }

        public Builder updatedAt(final Instant value) {
            this.updatedAt = value;
            return this;
        }

        public Builder version(final long value) {
            this.version = value;
            return this;
        }

        public FactionChest build() {
            return new FactionChest(this);
        }
    }
}

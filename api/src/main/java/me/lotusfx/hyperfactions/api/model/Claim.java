package me.lotusfx.hyperfactions.api.model;

import java.time.Instant;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * One claimed chunk and its flag overrides.
 */
public final class Claim {
    private final ChunkKey key;
    private final UUID factionId;
    private final UUID claimedBy;
    private final Instant claimedAt;
    private final Map<ClaimFlag, FlagState> flags;

    private Claim(final Builder builder) {
        this.key = Objects.requireNonNull(builder.key, "key");
        this.factionId = Objects.requireNonNull(builder.factionId, "factionId");
        this.claimedBy = builder.claimedBy;
        this.claimedAt = builder.claimedAt == null ? Instant.now() : builder.claimedAt;
        final EnumMap<ClaimFlag, FlagState> copy = new EnumMap<>(ClaimFlag.class);
        copy.putAll(builder.flags);
        this.flags = Collections.unmodifiableMap(copy);
    }

    public static Builder builder() {
        return new Builder();
    }

    public ChunkKey getKey() {
        return key;
    }

    public UUID getFactionId() {
        return factionId;
    }

    public UUID getClaimedBy() {
        return claimedBy;
    }

    public Instant getClaimedAt() {
        return claimedAt;
    }

    public Map<ClaimFlag, FlagState> getFlags() {
        return flags;
    }

    public FlagState getFlag(final ClaimFlag flag) {
        return flags.getOrDefault(flag, FlagState.DEFAULT);
    }

    public boolean flag(final ClaimFlag flag, final boolean fallback) {
        return getFlag(flag).resolvesTo(fallback);
    }

    public Builder toBuilder() {
        return new Builder()
                .key(key)
                .factionId(factionId)
                .claimedBy(claimedBy)
                .claimedAt(claimedAt)
                .flags(flags);
    }

    public static final class Builder {
        private ChunkKey key;
        private UUID factionId;
        private UUID claimedBy;
        private Instant claimedAt;
        private final EnumMap<ClaimFlag, FlagState> flags = new EnumMap<>(ClaimFlag.class);

        public Builder key(final ChunkKey value) {
            this.key = value;
            return this;
        }

        public Builder factionId(final UUID value) {
            this.factionId = value;
            return this;
        }

        public Builder claimedBy(final UUID value) {
            this.claimedBy = value;
            return this;
        }

        public Builder claimedAt(final Instant value) {
            this.claimedAt = value;
            return this;
        }

        public Builder flag(final ClaimFlag flag, final FlagState state) {
            if (state == null || state == FlagState.DEFAULT) {
                flags.remove(flag);
            } else {
                flags.put(flag, state);
            }
            return this;
        }

        public Builder flags(final Map<ClaimFlag, FlagState> values) {
            flags.clear();
            if (values != null) {
                flags.putAll(values);
            }
            return this;
        }

        public Claim build() {
            return new Claim(this);
        }
    }
}

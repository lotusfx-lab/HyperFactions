package me.lotusfx.hyperfactions.api.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Current level of one upgrade for one faction.
 */
public final class FactionUpgrade {
    private final UUID factionId;
    private final String upgradeId;
    private final int level;
    private final Instant purchasedAt;

    public FactionUpgrade(final UUID factionId, final String upgradeId, final int level,
                          final Instant purchasedAt) {
        this.factionId = Objects.requireNonNull(factionId, "factionId");
        this.upgradeId = Objects.requireNonNull(upgradeId, "upgradeId");
        this.level = level;
        this.purchasedAt = purchasedAt == null ? Instant.now() : purchasedAt;
    }

    public UUID getFactionId() {
        return factionId;
    }

    public String getUpgradeId() {
        return upgradeId;
    }

    public int getLevel() {
        return level;
    }

    public Instant getPurchasedAt() {
        return purchasedAt;
    }
}

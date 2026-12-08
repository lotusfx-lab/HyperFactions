package me.lotusfx.hyperfactions.api.service;

import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Player and faction power. Faction power is derived from member power plus upgrade/boost
 * modifiers.
 */
public interface PowerService {
    double getPower(UUID factionId);

    double getMaxPower(UUID factionId);

    double getPlayerPower(UUID playerId);

    double getMaxPlayerPower();

    void setPlayerPower(UUID playerId, double power);

    void addPlayerPower(UUID playerId, double delta);

    void onPlayerDeath(PlatformPlayer victim, PlatformPlayer killer);

    CompletableFuture<Void> saveAll();
}

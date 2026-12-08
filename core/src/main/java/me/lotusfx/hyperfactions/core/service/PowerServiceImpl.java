package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.api.service.PowerService;
import me.lotusfx.hyperfactions.api.service.UpgradeService;
import me.lotusfx.hyperfactions.core.config.Settings;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Power is derived from persisted member power; faction-level boosts and upgrade effects
 * are applied on read.
 */
public final class PowerServiceImpl implements PowerService {
    private final FactionService factions;
    private final UpgradeService upgrades;
    private final Executor executor;
    private volatile Settings.Power settings;

    public PowerServiceImpl(final FactionService factions, final UpgradeService upgrades,
                            final Settings settings, final Executor executor) {
        this.factions = factions;
        this.upgrades = upgrades;
        this.settings = settings.getPower();
        this.executor = executor;
    }

    public void reload(final Settings settings) {
        this.settings = settings.getPower();
    }

    @Override
    public double getPower(final UUID factionId) {
        double total = 0.0;
        for (final FactionMember member : factions.getMembers(factionId)) {
            total += member.getPower();
        }
        final Optional<Faction> faction = factions.getById(factionId);
        if (faction.isPresent()) {
            total += faction.get().getPowerBoost();
            total += upgrades.getEffect(factionId, "power-bonus");
        }
        return Math.max(settings.getMinPower(), total);
    }

    @Override
    public double getMaxPower(final UUID factionId) {
        final int members = factions.getMembers(factionId).size();
        double total = members * settings.getMaxPower();
        final Optional<Faction> faction = factions.getById(factionId);
        if (faction.isPresent()) {
            total += faction.get().getPowerBoost();
        }
        total += upgrades.getEffect(factionId, "max-power");
        return total;
    }

    @Override
    public double getPlayerPower(final UUID playerId) {
        return factions.getMember(playerId).map(FactionMember::getPower)
                .orElse(settings.getStartingPower());
    }

    @Override
    public double getMaxPlayerPower() {
        return settings.getMaxPower();
    }

    @Override
    public void setPlayerPower(final UUID playerId, final double power) {
        final Optional<FactionMember> found = factions.getMember(playerId);
        if (!found.isPresent()) {
            return;
        }
        final double clamped = Math.max(settings.getMinPower(), Math.min(settings.getMaxPower(), power));
        final FactionMember updated = found.get().toBuilder().power(clamped).build();
        factions.updateMember(updated);
    }

    @Override
    public void addPlayerPower(final UUID playerId, final double delta) {
        setPlayerPower(playerId, getPlayerPower(playerId) + delta);
    }

    @Override
    public void onPlayerDeath(final PlatformPlayer victim, final PlatformPlayer killer) {
        if (victim == null) {
            return;
        }
        addPlayerPower(victim.getId(), -settings.getDeathLoss());
        if (killer == null || killer.getId().equals(victim.getId())) {
            return;
        }
        final Optional<FactionMember> victimMember = factions.getMember(victim.getId());
        final Optional<FactionMember> killerMember = factions.getMember(killer.getId());
        if (!killerMember.isPresent()) {
            return;
        }
        if (victimMember.isPresent()
                && victimMember.get().getFactionId().equals(killerMember.get().getFactionId())) {
            return;
        }
        addPlayerPower(killer.getId(), settings.getKillGain());
        factions.updateMember(killerMember.get().toBuilder()
                .kills(killerMember.get().getKills() + 1).build());
        if (victimMember.isPresent()) {
            factions.updateMember(victimMember.get().toBuilder()
                    .deaths(victimMember.get().getDeaths() + 1).build());
        }
    }

    @Override
    public CompletableFuture<Void> saveAll() {
        final List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (final FactionMember member : factions.getAllMembers()) {
            futures.add(factions.updateMember(member));
        }
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }
}

package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.model.AccountType;
import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.LeaderboardEntry;
import me.lotusfx.hyperfactions.api.service.ClaimService;
import me.lotusfx.hyperfactions.api.service.EconomyService;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.api.service.LeaderboardService;
import me.lotusfx.hyperfactions.api.service.PowerService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Computes leaderboards from the hot caches. Bank rankings necessarily read the ledger.
 */
public final class LeaderboardServiceImpl implements LeaderboardService {
    private final FactionService factions;
    private final ClaimService claims;
    private final PowerService power;
    private final EconomyService economy;
    private final Executor executor;

    public LeaderboardServiceImpl(final FactionService factions, final ClaimService claims,
                                  final PowerService power, final EconomyService economy,
                                  final Executor executor) {
        this.factions = factions;
        this.claims = claims;
        this.power = power;
        this.economy = economy;
        this.executor = executor;
    }

    @Override
    public CompletableFuture<List<LeaderboardEntry>> top(final String type, final int limit) {
        return CompletableFuture.supplyAsync(() -> {
            final String key = type == null ? "power" : type.toLowerCase(Locale.ROOT);
            final List<Scored> scored = new ArrayList<>();
            for (final Faction faction : factions.getAll()) {
                scored.add(new Scored(faction, value(key, faction)));
            }
            scored.sort(Comparator.comparingDouble((Scored entry) -> entry.value).reversed());
            final List<LeaderboardEntry> result = new ArrayList<>();
            final int size = Math.min(Math.max(1, limit), scored.size());
            for (int i = 0; i < size; i++) {
                final Scored entry = scored.get(i);
                result.add(new LeaderboardEntry(i + 1, entry.faction.getId(),
                        entry.faction.getName(), entry.value));
            }
            return Collections.unmodifiableList(result);
        }, executor);
    }

    private double value(final String type, final Faction faction) {
        switch (type) {
            case "claims":
                return claims.getClaimCount(faction.getId());
            case "bank":
                return economy.getBalance(AccountType.FACTION, faction.getId().toString())
                        .join().doubleValue();
            case "kills":
                double kills = 0;
                for (final FactionMember member : factions.getMembers(faction.getId())) {
                    kills += member.getKills();
                }
                return kills;
            case "quests":
                double points = 0;
                for (final FactionMember member : factions.getMembers(faction.getId())) {
                    points += member.getQuestPoints();
                }
                return points;
            case "level":
                return faction.getLevel() + faction.getExperience() / 1000.0;
            case "power":
            default:
                return power.getPower(faction.getId());
        }
    }

    private static final class Scored {
        private final Faction faction;
        private final double value;

        private Scored(final Faction faction, final double value) {
            this.faction = faction;
            this.value = value;
        }
    }
}

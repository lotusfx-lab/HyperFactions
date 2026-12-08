package me.lotusfx.hyperfactions.api.service;

import me.lotusfx.hyperfactions.api.model.LeaderboardEntry;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Computed faction leaderboards. Supported types are {@code power}, {@code claims},
 * {@code bank}, {@code kills}, {@code quests} and {@code level}.
 */
public interface LeaderboardService {
    CompletableFuture<List<LeaderboardEntry>> top(String type, int limit);
}

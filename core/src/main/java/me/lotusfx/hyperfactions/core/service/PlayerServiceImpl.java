package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.PlayerSettings;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.api.service.PlayerService;
import me.lotusfx.hyperfactions.api.storage.Storage;
import me.lotusfx.hyperfactions.core.state.PlayerSettingsCache;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Player preferences with lazy persistence and in-flight request de-duplication.
 */
public final class PlayerServiceImpl implements PlayerService {
    private final Storage storage;
    private final FactionService factions;
    private final PlayerSettingsCache cache;
    private final Executor executor;
    private final Logger logger;
    private final ConcurrentHashMap<UUID, CompletableFuture<PlayerSettings>> loading =
            new ConcurrentHashMap<>();

    public PlayerServiceImpl(final Storage storage, final FactionService factions,
                             final PlayerSettingsCache cache, final Executor executor,
                             final Logger logger) {
        this.storage = storage;
        this.factions = factions;
        this.cache = cache;
        this.executor = executor;
        this.logger = logger;
    }

    public PlayerSettingsCache getCache() {
        return cache;
    }

    @Override
    public CompletableFuture<PlayerSettings> getSettings(final UUID playerId) {
        final Optional<PlayerSettings> cached = cache.get(playerId);
        if (cached.isPresent()) {
            return CompletableFuture.completedFuture(cached.get());
        }
        return loading.computeIfAbsent(playerId, id -> CompletableFuture.supplyAsync(() -> {
            try {
                final Optional<PlayerSettings> stored = storage.playerSettings().find(id).join();
                if (stored.isPresent()) {
                    cache.put(stored.get());
                    return stored.get();
                }
                final PlayerSettings defaults = PlayerSettings.builder().playerId(id).build();
                storage.playerSettings().save(defaults).join();
                cache.put(defaults);
                return defaults;
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not load settings for " + id, exception.getCause());
                final PlayerSettings defaults = PlayerSettings.builder().playerId(id).build();
                cache.put(defaults);
                return defaults;
            } finally {
                loading.remove(id);
            }
        }, executor));
    }

    @Override
    public CompletableFuture<Void> saveSettings(final PlayerSettings settings) {
        cache.put(settings);
        return CompletableFuture.runAsync(() -> {
            try {
                storage.playerSettings().save(settings).join();
            } catch (CompletionException exception) {
                logger.log(Level.WARNING, "Could not save settings for " + settings.getPlayerId(),
                        exception.getCause());
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> setLanguage(final UUID playerId, final String language) {
        return getSettings(playerId).thenCompose(settings ->
                saveSettings(settings.toBuilder().language(language).build()));
    }

    @Override
    public Optional<Faction> getFaction(final UUID playerId) {
        return factions.getByPlayer(playerId);
    }

    @Override
    public void onJoin(final PlatformPlayer player) {
        getSettings(player.getId());
    }

    @Override
    public void onQuit(final PlatformPlayer player) {
        // Settings are persisted when changed; nothing to flush on quit.
    }
}

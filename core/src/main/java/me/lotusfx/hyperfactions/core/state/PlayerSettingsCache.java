package me.lotusfx.hyperfactions.core.state;

import me.lotusfx.hyperfactions.api.model.PlayerSettings;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Last-known player preferences. Entries are loaded lazily and never evicted while the
 * server runs; the object is tiny.
 */
public final class PlayerSettingsCache {
    private final ConcurrentHashMap<UUID, PlayerSettings> settings = new ConcurrentHashMap<>();

    public Optional<PlayerSettings> get(final UUID playerId) {
        return Optional.ofNullable(settings.get(playerId));
    }

    public void put(final PlayerSettings value) {
        settings.put(value.getPlayerId(), value);
    }

    public void remove(final UUID playerId) {
        settings.remove(playerId);
    }

    /** Resolver used by the message service; unknown players use their client locale. */
    public String language(final UUID playerId) {
        final PlayerSettings value = settings.get(playerId);
        return value == null ? "auto" : value.getLanguage();
    }
}

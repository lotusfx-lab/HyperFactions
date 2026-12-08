package me.lotusfx.hyperfactions.api.event;

import java.time.Instant;

/**
 * Marker for core events. Platform adapters may publish gameplay events; plugins can
 * subscribe through {@link EventBus}.
 */
public interface Event {
    Instant getTimestamp();
}

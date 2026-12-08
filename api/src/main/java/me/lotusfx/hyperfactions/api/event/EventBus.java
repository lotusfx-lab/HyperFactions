package me.lotusfx.hyperfactions.api.event;

import java.util.function.Consumer;

/**
 * Typed, synchronous in-process event bus. Exceptions thrown by one listener do not stop
 * other listeners; the bus logs them.
 */
public interface EventBus {
    <T extends Event> void subscribe(Class<T> type, Consumer<T> listener);

    <T extends Event> void unsubscribe(Class<T> type, Consumer<T> listener);

    <T extends Event> void publish(T event);
}

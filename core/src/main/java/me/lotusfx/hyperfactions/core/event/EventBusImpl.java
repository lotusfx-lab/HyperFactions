package me.lotusfx.hyperfactions.core.event;

import me.lotusfx.hyperfactions.api.event.Event;
import me.lotusfx.hyperfactions.api.event.EventBus;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Small synchronous event bus. Listener failures are isolated and logged.
 */
public final class EventBusImpl implements EventBus {
    private final Map<Class<?>, List<Consumer<?>>> listeners = new ConcurrentHashMap<>();
    private final Logger logger;

    public EventBusImpl(final Logger logger) {
        this.logger = logger;
    }

    @Override
    public <T extends Event> void subscribe(final Class<T> type, final Consumer<T> listener) {
        listeners.computeIfAbsent(type, key -> new CopyOnWriteArrayList<>()).add(listener);
    }

    @Override
    public <T extends Event> void unsubscribe(final Class<T> type, final Consumer<T> listener) {
        final List<Consumer<?>> list = listeners.get(type);
        if (list != null) {
            list.remove(listener);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Event> void publish(final T event) {
        publish(event, event.getClass());
        // Also notify listeners registered for a supertype such as Event.class.
        for (final Map.Entry<Class<?>, List<Consumer<?>>> entry : listeners.entrySet()) {
            final Class<?> type = entry.getKey();
            if (type != event.getClass() && type.isAssignableFrom(event.getClass())) {
                notifyAll(entry.getValue(), event);
            }
        }
    }

    private <T extends Event> void publish(final T event, final Class<?> type) {
        final List<Consumer<?>> list = listeners.get(type);
        if (list != null) {
            notifyAll(list, event);
        }
    }

    @SuppressWarnings("unchecked")
    private void notifyAll(final List<Consumer<?>> list, final Event event) {
        for (final Consumer<?> listener : list) {
            try {
                ((Consumer<Event>) listener).accept(event);
            } catch (RuntimeException exception) {
                logger.log(Level.WARNING, "Event listener failed for " + event.getClass().getSimpleName(),
                        exception);
            }
        }
    }
}

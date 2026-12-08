package me.lotusfx.hyperfactions.platform.bukkit.event;

import me.lotusfx.hyperfactions.api.event.EventBus;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Bridges HyperFactions platform-independent {@link EventBus} events to Bukkit custom events.
 * Bukkit plugins can listen with {@code @EventHandler} on the Bukkit event classes in this package.
 */
public final class BukkitEventBridge {

    private final JavaPlugin plugin;
    private final EventBus eventBus;

    public BukkitEventBridge(JavaPlugin plugin, EventBus eventBus) {
        this.plugin = plugin;
        this.eventBus = eventBus;
    }

    /** Register forwarders for all HyperFactions events. */
    public void register() {
        eventBus.subscribe(me.lotusfx.hyperfactions.api.event.FactionCreateEvent.class,
                e -> dispatch(new FactionCreateEvent(e)));

        eventBus.subscribe(me.lotusfx.hyperfactions.api.event.FactionDisbandEvent.class,
                e -> dispatch(new FactionDisbandEvent(e)));

        eventBus.subscribe(me.lotusfx.hyperfactions.api.event.ClaimChangeEvent.class,
                e -> dispatch(new ClaimChangeEvent(e)));

        eventBus.subscribe(me.lotusfx.hyperfactions.api.event.EconomyTransactionEvent.class,
                e -> dispatch(new EconomyTransactionEvent(e)));

        eventBus.subscribe(me.lotusfx.hyperfactions.api.event.QuestProgressEvent.class,
                e -> dispatch(new QuestProgressEvent(e)));

        eventBus.subscribe(me.lotusfx.hyperfactions.api.event.RelationChangeEvent.class,
                e -> dispatch(new RelationChangeEvent(e)));
    }

    /** Dispatch a Bukkit event on the server thread. */
    public void dispatch(org.bukkit.event.Event event) {
        if (event == null) return;
        try {
            if (Bukkit.isPrimaryThread()) {
                Bukkit.getPluginManager().callEvent(event);
            } else {
                Bukkit.getScheduler().runTask(plugin, new Runnable() {
                    @Override
                    public void run() {
                        Bukkit.getPluginManager().callEvent(event);
                    }
                });
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to dispatch Bukkit event " + event.getEventName() + ": " + e.getMessage());
        }
    }

    public EventBus getEventBus() {
        return eventBus;
    }
}

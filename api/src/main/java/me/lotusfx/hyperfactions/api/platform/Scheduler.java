package me.lotusfx.hyperfactions.api.platform;

import me.lotusfx.hyperfactions.api.model.Location;

/**
 * Tick-based scheduler abstraction. Folia adapters should route {@link #runAtEntity} and
 * {@link #runAtLocation} to the correct region scheduler.
 */
public interface Scheduler {
    ScheduledTask runAsync(Runnable task);

    ScheduledTask runSync(Runnable task);

    ScheduledTask runLater(Runnable task, long delayTicks);

    ScheduledTask runLaterAsync(Runnable task, long delayTicks);

    ScheduledTask runTimer(Runnable task, long delayTicks, long periodTicks);

    ScheduledTask runTimerAsync(Runnable task, long delayTicks, long periodTicks);

    ScheduledTask runAtEntity(PlatformPlayer player, Runnable task);

    ScheduledTask runAtLocation(Location location, Runnable task);
}

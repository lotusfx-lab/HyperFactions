package me.lotusfx.hyperfactions.platform.bukkit;

import me.lotusfx.hyperfactions.api.model.Location;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.platform.ScheduledTask;
import me.lotusfx.hyperfactions.api.platform.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;

/**
 * Bukkit scheduler adapter.
 */
public class BukkitScheduler implements Scheduler {

    private final org.bukkit.plugin.java.JavaPlugin plugin;

    public BukkitScheduler(org.bukkit.plugin.java.JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public ScheduledTask runAsync(Runnable task) {
        BukkitTask bukkitTask = Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
        return new BukkitScheduledTask(bukkitTask);
    }

    @Override
    public ScheduledTask runSync(Runnable task) {
        BukkitTask bukkitTask = Bukkit.getScheduler().runTask(plugin, task);
        return new BukkitScheduledTask(bukkitTask);
    }

    @Override
    public ScheduledTask runLater(Runnable task, long delayTicks) {
        BukkitTask bukkitTask = Bukkit.getScheduler().runTaskLater(plugin, task, delayTicks);
        return new BukkitScheduledTask(bukkitTask);
    }

    @Override
    public ScheduledTask runLaterAsync(Runnable task, long delayTicks) {
        BukkitTask bukkitTask = Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, task, delayTicks);
        return new BukkitScheduledTask(bukkitTask);
    }

    @Override
    public ScheduledTask runTimer(Runnable task, long delayTicks, long periodTicks) {
        BukkitTask bukkitTask = Bukkit.getScheduler().runTaskTimer(plugin, task, delayTicks, periodTicks);
        return new BukkitScheduledTask(bukkitTask);
    }

    @Override
    public ScheduledTask runTimerAsync(Runnable task, long delayTicks, long periodTicks) {
        BukkitTask bukkitTask = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, task, delayTicks, periodTicks);
        return new BukkitScheduledTask(bukkitTask);
    }

    @Override
    public ScheduledTask runAtEntity(PlatformPlayer player, Runnable task) {
        // Bukkit doesn't have entity-specific scheduling; use regular sync
        return runSync(task);
    }

    @Override
    public ScheduledTask runAtLocation(Location location, Runnable task) {
        // Bukkit doesn't have location-specific scheduling; use regular sync
        return runSync(task);
    }

    private static class BukkitScheduledTask implements ScheduledTask {
        private final BukkitTask task;

        BukkitScheduledTask(BukkitTask task) {
            this.task = task;
        }

        @Override
        public void cancel() {
            task.cancel();
        }

        @Override
        public boolean isCancelled() {
            try {
                java.lang.reflect.Method m = task.getClass().getMethod("isCancelled");
                return (Boolean) m.invoke(task);
            } catch (Exception e) {
                return false;
            }
        }
    }
}
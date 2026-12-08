package dev.hyperfactions.api.platform;

/**
 * Handle for a scheduled task.
 */
public interface ScheduledTask {
    boolean isCancelled();

    void cancel();
}

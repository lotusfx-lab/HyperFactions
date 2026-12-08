package me.lotusfx.hyperfactions.api.platform;

/**
 * Callback the platform invokes for a registered root command. Returning false lets the
 * platform print its own usage message.
 */
public interface CommandExecutor {
    boolean execute(CommandSource source, String label, String[] args);
}

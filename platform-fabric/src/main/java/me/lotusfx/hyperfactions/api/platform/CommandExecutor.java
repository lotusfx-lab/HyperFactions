package me.lotusfx.hyperfactions.api.platform;

import me.lotusfx.hyperfactions.api.service.ActionResult;
import me.lotusfx.hyperfactions.api.service.OperationResult;

/**
 * Interface for executing commands in the Fabric environment.
 */
public interface CommandExecutor {
    /**
     * Execute a command string.
     * @param command the command to execute
     * @return ActionResult containing success/failure information
     */
    ActionResult<Void> execute(String command);
}

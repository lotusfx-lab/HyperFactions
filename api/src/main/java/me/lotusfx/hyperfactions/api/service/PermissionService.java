package me.lotusfx.hyperfactions.api.service;

import me.lotusfx.hyperfactions.api.model.FactionRole;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;

/**
 * Server permission checks and faction role permission matrix.
 */
public interface PermissionService {
    boolean has(PlatformPlayer player, String permission);

    boolean hasRole(PlatformPlayer player, FactionRole minimumRole);

    /**
     * Checks the configured role matrix for an action such as {@code claim} or
     * {@code invite}. Leaders always pass.
     */
    boolean hasFactionAction(PlatformPlayer player, String action);

    java.util.Set<String> getEffectivePermissions(PlatformPlayer player);
}

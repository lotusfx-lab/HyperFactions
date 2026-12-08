package dev.hyperfactions.core.service;

import dev.hyperfactions.api.model.FactionMember;
import dev.hyperfactions.api.model.FactionRole;
import dev.hyperfactions.api.platform.PlatformPlayer;
import dev.hyperfactions.api.service.FactionService;
import dev.hyperfactions.api.service.PermissionService;
import dev.hyperfactions.core.config.Settings;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Platform permission checks combined with the configurable faction role matrix.
 */
public final class PermissionServiceImpl implements PermissionService {
    private final FactionService factions;
    private volatile Settings settings;

    public PermissionServiceImpl(final FactionService factions, final Settings settings) {
        this.factions = factions;
        this.settings = settings;
    }

    public void reload(final Settings settings) {
        this.settings = settings;
    }

    @Override
    public boolean has(final PlatformPlayer player, final String permission) {
        return player != null && (player.isOp() || player.hasPermission(permission));
    }

    @Override
    public boolean hasRole(final PlatformPlayer player, final FactionRole minimumRole) {
        return factions.getMember(player.getId())
                .map(member -> member.getRole().atLeast(minimumRole))
                .orElse(false);
    }

    @Override
    public boolean hasFactionAction(final PlatformPlayer player, final String action) {
        final Optional<FactionMember> member = factions.getMember(player.getId());
        if (!member.isPresent()) {
            return false;
        }
        if (member.get().getRole() == FactionRole.LEADER) {
            return true;
        }
        final FactionRole required = settings.getPermissions().requiredFor(action, FactionRole.MEMBER);
        return member.get().getRole().atLeast(required);
    }

    @Override
    public Set<String> getEffectivePermissions(final PlatformPlayer player) {
        final Optional<FactionMember> member = factions.getMember(player.getId());
        if (!member.isPresent()) {
            return Collections.emptySet();
        }
        final Set<String> result = new LinkedHashSet<>();
        result.add("hyperfactions.use");
        for (final String action : settings.getPermissions().getActionMinimumRole().keySet()) {
            if (hasFactionAction(player, action)) {
                result.add("hyperfactions.faction." + action);
            }
        }
        return Collections.unmodifiableSet(result);
    }
}

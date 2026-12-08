package me.lotusfx.hyperfactions.api.platform;

import me.lotusfx.hyperfactions.api.model.StoredItem;

import java.util.Optional;
import java.util.UUID;

/**
 * Platform-neutral player operations needed by the core. Native objects stay inside the
 * adapter.
 */
public interface PlatformPlayer extends CommandSource {
    UUID getId();

    String getDisplayName();

    boolean isOnline();

    String getLocale();

    me.lotusfx.hyperfactions.api.model.Location getLocation();

    String getWorld();

    void sendActionBar(String legacyText);

    void sendTitle(String title, String subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks);

    void playSound(String sound, float volume, float pitch);

    void teleport(me.lotusfx.hyperfactions.api.model.Location location);

    void giveItem(StoredItem item);

    void giveExperience(int amount);

    boolean performCommand(String command);

    @Override
    default boolean isPlayer() {
        return true;
    }

    @Override
    default Optional<PlatformPlayer> getPlayer() {
        return Optional.of(this);
    }
}

package me.lotusfx.hyperfactions.api.service;

import me.lotusfx.hyperfactions.api.model.ChatChannel;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;

import java.util.UUID;

/**
 * Chat channel selection and routing.
 */
public interface ChatService {
    ChatChannel getChannel(UUID playerId);

    void setChannel(UUID playerId, ChatChannel channel);

    /**
     * Routes a chat message. Returns true when the event should be cancelled because the
     * core handled it.
     */
    boolean handleChat(PlatformPlayer player, String message);

    void sendToChannel(PlatformPlayer sender, ChatChannel channel, String message);

    void sendSpy(PlatformPlayer sender, ChatChannel channel, String message);
}

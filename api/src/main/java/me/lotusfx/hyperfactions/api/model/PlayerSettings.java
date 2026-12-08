package me.lotusfx.hyperfactions.api.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Per-player preferences persisted independently of the platform.
 */
public final class PlayerSettings {
    private final UUID playerId;
    private final String language;
    private final boolean mapEnabled;
    private final ChatChannel chatChannel;
    private final boolean claimNotifications;
    private final boolean questNotifications;
    private final boolean spy;
    private final Instant updatedAt;

    private PlayerSettings(final Builder builder) {
        this.playerId = Objects.requireNonNull(builder.playerId, "playerId");
        this.language = builder.language == null ? "auto" : builder.language;
        this.mapEnabled = builder.mapEnabled;
        this.chatChannel = builder.chatChannel == null ? ChatChannel.GLOBAL : builder.chatChannel;
        this.claimNotifications = builder.claimNotifications;
        this.questNotifications = builder.questNotifications;
        this.spy = builder.spy;
        this.updatedAt = builder.updatedAt == null ? Instant.now() : builder.updatedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getLanguage() {
        return language;
    }

    public boolean isMapEnabled() {
        return mapEnabled;
    }

    public ChatChannel getChatChannel() {
        return chatChannel;
    }

    public boolean isClaimNotifications() {
        return claimNotifications;
    }

    public boolean isQuestNotifications() {
        return questNotifications;
    }

    public boolean isSpy() {
        return spy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Builder toBuilder() {
        return new Builder()
                .playerId(playerId)
                .language(language)
                .mapEnabled(mapEnabled)
                .chatChannel(chatChannel)
                .claimNotifications(claimNotifications)
                .questNotifications(questNotifications)
                .spy(spy)
                .updatedAt(updatedAt);
    }

    public static final class Builder {
        private UUID playerId;
        private String language = "auto";
        private boolean mapEnabled = true;
        private ChatChannel chatChannel = ChatChannel.GLOBAL;
        private boolean claimNotifications = true;
        private boolean questNotifications = true;
        private boolean spy;
        private Instant updatedAt = Instant.now();

        public Builder playerId(final UUID value) {
            this.playerId = value;
            return this;
        }

        public Builder language(final String value) {
            this.language = value;
            return this;
        }

        public Builder mapEnabled(final boolean value) {
            this.mapEnabled = value;
            return this;
        }

        public Builder chatChannel(final ChatChannel value) {
            this.chatChannel = value;
            return this;
        }

        public Builder claimNotifications(final boolean value) {
            this.claimNotifications = value;
            return this;
        }

        public Builder questNotifications(final boolean value) {
            this.questNotifications = value;
            return this;
        }

        public Builder spy(final boolean value) {
            this.spy = value;
            return this;
        }

        public Builder updatedAt(final Instant value) {
            this.updatedAt = value;
            return this;
        }

        public PlayerSettings build() {
            return new PlayerSettings(this);
        }
    }
}

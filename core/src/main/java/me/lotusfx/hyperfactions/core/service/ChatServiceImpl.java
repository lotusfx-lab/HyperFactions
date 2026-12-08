package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.model.ChatChannel;
import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRelation;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.ChatService;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.core.config.Settings;
import me.lotusfx.hyperfactions.core.text.MessageService;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Routes faction, ally, truce, local and global chat through configurable MiniMessage
 * formats.
 */
public final class ChatServiceImpl implements ChatService {
    private final Platform platform;
    private final FactionService factions;
    private final MessageService messages;
    private final Map<UUID, ChatChannel> channels = new ConcurrentHashMap<>();
    private volatile Settings.Chat settings;

    public ChatServiceImpl(final Platform platform, final FactionService factions,
                           final MessageService messages, final Settings settings) {
        this.platform = platform;
        this.factions = factions;
        this.messages = messages;
        this.settings = settings.getChat();
    }

    public void reload(final Settings settings) {
        this.settings = settings.getChat();
    }

    @Override
    public ChatChannel getChannel(final UUID playerId) {
        return channels.getOrDefault(playerId, ChatChannel.GLOBAL);
    }

    @Override
    public void setChannel(final UUID playerId, final ChatChannel channel) {
        if (channel == null || channel == ChatChannel.GLOBAL) {
            channels.remove(playerId);
        } else {
            channels.put(playerId, channel);
        }
    }

    @Override
    public boolean handleChat(final PlatformPlayer player, final String message) {
        if (!settings.isEnabled() || message == null || message.trim().isEmpty()) {
            return false;
        }
        final ChatChannel channel = getChannel(player.getId());
        if (channel == ChatChannel.GLOBAL) {
            return false;
        }
        sendToChannel(player, channel, message);
        return true;
    }

    @Override
    public void sendToChannel(final PlatformPlayer sender, final ChatChannel channel,
                              final String message) {
        final Optional<FactionMember> member = factions.getMember(sender.getId());
        if ((channel == ChatChannel.FACTION || channel == ChatChannel.ALLY || channel == ChatChannel.TRUCE)
                && !member.isPresent()) {
            messages.send(sender, "chat.no-faction");
            return;
        }
        final String format = settings.getFormats().getOrDefault(
                channel.name().toLowerCase(Locale.ROOT),
                "<gray>[F]</gray> <white>%player%</white><gray>:</gray> <white>%message%</white>");
        final String rendered = messages.getLanguages().getRenderer().render(
                format.replace("%player%", sender.getName())
                        .replace("%message%", message)
                        .replace("%faction%", member.map(value -> factions.getById(value.getFactionId())
                                .map(Faction::getName).orElse("")).orElse(""))
                        .replace("%tag%", member.map(value -> factions.getById(value.getFactionId())
                                .map(Faction::getTag).orElse("")).orElse(""))
                        .replace("%role%", member.map(value -> value.getRole().name()).orElse(""))
                        .replace("%world%", sender.getWorld()));
        final Set<UUID> recipients = recipients(sender, channel, member.orElse(null));
        for (final PlatformPlayer online : platform.getOnlinePlayers()) {
            if (recipients.contains(online.getId()) || online.getId().equals(sender.getId())) {
                online.sendMessage(rendered);
            }
        }
        sendSpy(sender, channel, message);
    }

    private Set<UUID> recipients(final PlatformPlayer sender, final ChatChannel channel,
                                 final FactionMember member) {
        final Set<UUID> result = new HashSet<>();
        if (channel == ChatChannel.LOCAL) {
            for (final PlatformPlayer online : platform.getOnlinePlayers()) {
                if (online.getWorld().equals(sender.getWorld())
                        && online.getLocation().distanceSquared(sender.getLocation())
                        <= (double) settings.getLocalRadius() * settings.getLocalRadius()) {
                    result.add(online.getId());
                }
            }
            return result;
        }
        if (member == null) {
            return result;
        }
        if (channel == ChatChannel.FACTION) {
            for (final FactionMember other : factions.getMembers(member.getFactionId())) {
                result.add(other.getPlayerId());
            }
            return result;
        }
        for (final Faction other : factions.getAll()) {
            if (other.getId().equals(member.getFactionId())) {
                continue;
            }
            final FactionRelation relation = factions.getRelation(member.getFactionId(), other.getId());
            if ((channel == ChatChannel.ALLY && relation == FactionRelation.ALLY)
                    || (channel == ChatChannel.TRUCE && relation == FactionRelation.TRUCE)) {
                for (final FactionMember otherMember : factions.getMembers(other.getId())) {
                    result.add(otherMember.getPlayerId());
                }
            }
        }
        return result;
    }

    @Override
    public void sendSpy(final PlatformPlayer sender, final ChatChannel channel, final String message) {
        final String rendered = messages.getLanguages().getRenderer().render(
                "<dark_gray>[SPY]</dark_gray> <gray>(" + channel.name().toLowerCase(Locale.ROOT)
                        + ")</gray> <white>" + sender.getName() + "</white><gray>:</gray> <gray>"
                        + message + "</gray>");
        for (final PlatformPlayer online : platform.getOnlinePlayers()) {
            if (online.getId().equals(sender.getId())) {
                continue;
            }
            if (online.hasPermission(settings.getSpyPermission())) {
                online.sendMessage(rendered);
            }
        }
    }
}

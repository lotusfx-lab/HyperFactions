package me.lotusfx.hyperfactions.core.text;

import me.lotusfx.hyperfactions.api.platform.CommandSource;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.core.config.Settings;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * Resolves language, applies placeholders, renders MiniMessage to legacy text and sends
 * it. Console senders always use the server default language.
 */
public final class MessageService {
    private final LanguageManager languages;
    private final Settings.Messages config;
    private final Platform platform;
    private final Function<UUID, String> languageResolver;
    private final String renderedPrefix;

    public MessageService(final LanguageManager languages, final Settings.Messages config,
                          final Platform platform, final Function<UUID, String> languageResolver) {
        this.languages = languages;
        this.config = config;
        this.platform = platform;
        this.languageResolver = languageResolver;
        this.renderedPrefix = languages.getRenderer().render(config.getPrefix());
    }

    public LanguageManager getLanguages() {
        return languages;
    }

    public String getPrefix() {
        return renderedPrefix;
    }

    public String language(final PlatformPlayer player) {
        return language(player.getId(), player.getLocale());
    }

    public String language(final UUID playerId, final String locale) {
        final String preference = playerId == null ? null : languageResolver.apply(playerId);
        if (preference != null && !preference.isEmpty() && !"auto".equalsIgnoreCase(preference)) {
            return languages.resolveCode(preference);
        }
        if (config.isUsePlayerLocale() && locale != null && !locale.isEmpty()) {
            return languages.resolveCode(locale);
        }
        return languages.getDefaultLanguage();
    }

    public String format(final PlatformPlayer player, final String key,
                         final Map<String, String> placeholders) {
        return languages.format(language(player), key, placeholders);
    }

    public String format(final PlatformPlayer player, final String key) {
        return format(player, key, Collections.<String, String>emptyMap());
    }

    public String formatFor(final String language, final String key,
                            final Map<String, String> placeholders) {
        return languages.format(languages.resolveCode(language), key, placeholders);
    }

    public String formatFor(final String language, final String key) {
        return formatFor(language, key, Collections.<String, String>emptyMap());
    }

    public String format(final CommandSource source, final String key,
                         final Map<String, String> placeholders) {
        if (source.getPlayer().isPresent()) {
            return format(source.getPlayer().get(), key, placeholders);
        }
        return languages.format(languages.getDefaultLanguage(), key, placeholders);
    }

    public String format(final CommandSource source, final String key) {
        return format(source, key, Collections.<String, String>emptyMap());
    }

    public void send(final PlatformPlayer player, final String key) {
        send(player, key, Collections.<String, String>emptyMap());
    }

    public void send(final PlatformPlayer player, final String key,
                     final Map<String, String> placeholders) {
        final String rendered = format(player, key, placeholders);
        boolean first = true;
        for (final String line : rendered.split("\\n", -1)) {
            player.sendMessage(first ? renderedPrefix + line : line);
            first = false;
        }
    }

    public void sendRaw(final PlatformPlayer player, final String key,
                        final Map<String, String> placeholders) {
        player.sendMessage(format(player, key, placeholders));
    }

    public void send(final CommandSource source, final String key,
                     final Map<String, String> placeholders) {
        if (source.getPlayer().isPresent()) {
            send(source.getPlayer().get(), key, placeholders);
            return;
        }
        final String rendered = languages.format(languages.getDefaultLanguage(), key, placeholders);
        for (final String line : rendered.split("\\n", -1)) {
            source.sendMessage(line);
        }
    }

    public void send(final CommandSource source, final String key) {
        send(source, key, Collections.<String, String>emptyMap());
    }

    public void sendRaw(final CommandSource source, final String key,
                        final Map<String, String> placeholders) {
        if (source.getPlayer().isPresent()) {
            sendRaw(source.getPlayer().get(), key, placeholders);
            return;
        }
        source.sendMessage(languages.format(languages.getDefaultLanguage(), key, placeholders));
    }

    public void sendRaw(final CommandSource source, final String key) {
        sendRaw(source, key, Collections.<String, String>emptyMap());
    }

    /** Sends an already-authored MiniMessage string, e.g. a faction MOTD. */
    public void sendRendered(final PlatformPlayer player, final String input) {
        player.sendMessage(languages.getRenderer().render(input));
    }

    public void broadcast(final String key, final Map<String, String> placeholders) {
        for (final PlatformPlayer player : platform.getOnlinePlayers()) {
            send(player, key, placeholders);
        }
    }
}

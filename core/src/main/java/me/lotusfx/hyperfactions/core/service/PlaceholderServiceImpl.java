package me.lotusfx.hyperfactions.core.service;

import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRelation;
import me.lotusfx.hyperfactions.api.model.Location;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.platform.PlatformPlayer;
import me.lotusfx.hyperfactions.api.service.ClaimService;
import me.lotusfx.hyperfactions.api.service.FactionService;
import me.lotusfx.hyperfactions.api.service.PlaceholderService;
import me.lotusfx.hyperfactions.api.service.PowerService;
import me.lotusfx.hyperfactions.core.config.Settings;

import java.text.DecimalFormat;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Built-in placeholder expansion shared by PlaceholderAPI, chat and GUIs.
 */
public final class PlaceholderServiceImpl implements PlaceholderService {
    private static final DecimalFormat NUMBER = new DecimalFormat("0.##");
    private static final Pattern RELATION = Pattern.compile("%(?:hyperfactions|hf)_relation_([A-Za-z0-9_]+)%");

    private final Platform platform;
    private final FactionService factions;
    private final ClaimService claims;
    private final PowerService power;
    private volatile Settings settings;

    public PlaceholderServiceImpl(final Platform platform, final FactionService factions,
                                  final ClaimService claims, final PowerService power,
                                  final Settings settings) {
        this.platform = platform;
        this.factions = factions;
        this.claims = claims;
        this.power = power;
        this.settings = settings;
    }

    public void reload(final Settings settings) {
        this.settings = settings;
    }

    @Override
    public String resolve(final PlatformPlayer player, final String text) {
        return player == null || text == null ? text : replace(player.getId(), text);
    }

    @Override
    public String resolve(final UUID playerId, final String text) {
        return playerId == null || text == null ? text : replace(playerId, text);
    }

    private String replace(final UUID playerId, final String text) {
        String result = text;
        final Optional<FactionMember> member = factions.getMember(playerId);
        final Optional<Faction> faction = member.flatMap(value -> factions.getById(value.getFactionId()));
        final PlatformPlayer online = platform.getPlayer(playerId).orElse(null);
        final String playerName = online != null ? online.getName() : member
                .map(FactionMember::getLastKnownName).orElse("Player");
        final String factionName = faction.map(Faction::getName).orElse("");
        final String tag = faction.map(Faction::getTag).orElse("");
        final String role = member.map(value -> value.getRole().name()).orElse("");
        final int claimCount = faction.map(value -> claims.getClaimCount(value.getId())).orElse(0);
        final int maxClaims = faction.isPresent()
                ? settings.getClaims().getMaxClaims() + (int) Math.floor(0) : settings.getClaims().getMaxClaims();
        final double powerValue = faction.map(value -> power.getPower(value.getId())).orElse(0.0);
        final double maxPower = faction.map(value -> power.getMaxPower(value.getId())).orElse(0.0);
        final int members = faction.map(value -> factions.getMembers(value.getId()).size()).orElse(0);
        final int onlineMembers = faction.map(value -> factions.getOnlineMembers(value.getId())).orElse(0);
        final String leader = faction.flatMap(value -> platform.getPlayer(value.getLeaderId())
                .map(PlatformPlayer::getName)).orElse(faction.map(value -> value.getLeaderId().toString())
                .orElse(""));
        final Location location = online == null ? null : online.getLocation();

        result = result.replace("%hyperfactions_player%", playerName)
                .replace("%hf_player%", playerName)
                .replace("%hyperfactions_faction%", factionName)
                .replace("%hf_faction%", factionName)
                .replace("%hyperfactions_faction_tag%", tag)
                .replace("%hf_faction_tag%", tag)
                .replace("%hyperfactions_faction_name%", factionName)
                .replace("%hyperfactions_role%", role)
                .replace("%hf_role%", role)
                .replace("%hyperfactions_leader%", leader)
                .replace("%hyperfactions_description%", faction.map(Faction::getDescription).orElse(""))
                .replace("%hyperfactions_motd%", faction.map(Faction::getMotd).orElse(""))
                .replace("%hyperfactions_power%", NUMBER.format(powerValue))
                .replace("%hf_power%", NUMBER.format(powerValue))
                .replace("%hyperfactions_maxpower%", NUMBER.format(maxPower))
                .replace("%hf_maxpower%", NUMBER.format(maxPower))
                .replace("%hyperfactions_claims%", String.valueOf(claimCount))
                .replace("%hf_claims%", String.valueOf(claimCount))
                .replace("%hyperfactions_maxclaims%", String.valueOf(maxClaims))
                .replace("%hyperfactions_members%", String.valueOf(members))
                .replace("%hyperfactions_online%", String.valueOf(onlineMembers))
                .replace("%hyperfactions_online_members%", String.valueOf(onlineMembers))
                .replace("%hyperfactions_world%", location == null ? "" : location.getWorld())
                .replace("%hyperfactions_language%", settings.getMessages().getDefaultLanguage());
        if (location != null) {
            result = result.replace("%hyperfactions_chunk_x%", String.valueOf(location.toChunkKey().getX()))
                    .replace("%hyperfactions_chunk_z%", String.valueOf(location.toChunkKey().getZ()));
        }
        final Matcher matcher = RELATION.matcher(result);
        final StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            final String target = matcher.group(1);
            final Optional<Faction> other = factions.getByName(target);
            final FactionRelation relation = faction.isPresent() && other.isPresent()
                    ? factions.getRelation(faction.get().getId(), other.get().getId())
                    : FactionRelation.NEUTRAL;
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(relation.name()));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }
}

package me.lotusfx.hyperfactions.core.state;

import me.lotusfx.hyperfactions.api.model.Faction;
import me.lotusfx.hyperfactions.api.model.FactionMember;
import me.lotusfx.hyperfactions.api.model.FactionRelation;
import me.lotusfx.hyperfactions.api.model.Invite;
import me.lotusfx.hyperfactions.api.model.RelationEntry;
import me.lotusfx.hyperfactions.api.storage.Storage;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hot in-memory state for factions, members, relations and invitations. Mutations are
 * applied only after the matching repository write succeeds.
 */
public final class FactionCache {
    private final Map<UUID, Faction> factions = new ConcurrentHashMap<>();
    private final Map<String, UUID> byName = new ConcurrentHashMap<>();
    private final Map<UUID, FactionMember> membersByPlayer = new ConcurrentHashMap<>();
    private final Map<UUID, Map<UUID, FactionMember>> membersByFaction = new ConcurrentHashMap<>();
    private final Map<RelationKey, FactionRelation> relations = new ConcurrentHashMap<>();
    private final Map<UUID, List<Invite>> invitesByPlayer = new ConcurrentHashMap<>();

    public void load(final Storage storage) {
        factions.clear();
        byName.clear();
        membersByPlayer.clear();
        membersByFaction.clear();
        relations.clear();
        invitesByPlayer.clear();

        for (final Faction faction : storage.factions().findAll().join()) {
            index(faction);
        }
        for (final FactionMember member : storage.members().findAll().join()) {
            index(member);
        }
        for (final RelationEntry entry : storage.relations().findAll().join()) {
            relations.put(new RelationKey(entry.getFactionId(), entry.getOtherFactionId()),
                    entry.getRelation());
        }
    }

    public Collection<Faction> factions() {
        return Collections.unmodifiableCollection(factions.values());
    }

    public Optional<Faction> faction(final UUID id) {
        return Optional.ofNullable(id == null ? null : factions.get(id));
    }

    public Optional<Faction> factionByName(final String name) {
        if (name == null) {
            return Optional.empty();
        }
        final UUID id = byName.get(name.toLowerCase(Locale.ROOT));
        return Optional.ofNullable(id == null ? null : factions.get(id));
    }

    public Optional<FactionMember> member(final UUID playerId) {
        return Optional.ofNullable(playerId == null ? null : membersByPlayer.get(playerId));
    }

    public List<FactionMember> membersOf(final UUID factionId) {
        final Map<UUID, FactionMember> members = membersByFaction.get(factionId);
        return members == null ? Collections.<FactionMember>emptyList()
                : Collections.unmodifiableList(new ArrayList<>(members.values()));
    }

    public List<FactionMember> allMembers() {
        return new ArrayList<>(membersByPlayer.values());
    }

    public void index(final Faction faction) {
        final Faction previous = factions.put(faction.getId(), faction);
        if (previous != null) {
            byName.remove(previous.getName().toLowerCase(Locale.ROOT));
        }
        byName.put(faction.getName().toLowerCase(Locale.ROOT), faction.getId());
    }

    public void removeFaction(final UUID factionId) {
        final Faction removed = factions.remove(factionId);
        if (removed != null) {
            byName.remove(removed.getName().toLowerCase(Locale.ROOT));
        }
        final Map<UUID, FactionMember> members = membersByFaction.remove(factionId);
        if (members != null) {
            for (final UUID playerId : members.keySet()) {
                membersByPlayer.remove(playerId);
            }
        }
        relations.keySet().removeIf(key -> key.involves(factionId));
        invitesByPlayer.values().forEach(list -> list.removeIf(invite -> invite.getFactionId().equals(factionId)));
    }

    public void index(final FactionMember member) {
        final FactionMember previous = membersByPlayer.put(member.getPlayerId(), member);
        if (previous != null && !previous.getFactionId().equals(member.getFactionId())) {
            membersOfMutable(previous.getFactionId()).remove(member.getPlayerId());
        }
        membersOfMutable(member.getFactionId()).put(member.getPlayerId(), member);
    }

    public void removeMember(final UUID playerId) {
        final FactionMember removed = membersByPlayer.remove(playerId);
        if (removed != null) {
            final Map<UUID, FactionMember> members = membersByFaction.get(removed.getFactionId());
            if (members != null) {
                members.remove(playerId);
            }
        }
    }

    public void removeMembers(final UUID factionId) {
        final Map<UUID, FactionMember> members = membersByFaction.remove(factionId);
        if (members != null) {
            for (final UUID playerId : members.keySet()) {
                membersByPlayer.remove(playerId);
            }
        }
    }

    public void setRelation(final UUID first, final UUID second, final FactionRelation relation) {
        relations.put(new RelationKey(first, second), relation);
    }

    public void removeRelation(final UUID first, final UUID second) {
        relations.remove(new RelationKey(first, second));
    }

    public FactionRelation relation(final UUID first, final UUID second) {
        if (first == null || second == null) {
            return FactionRelation.NEUTRAL;
        }
        if (first.equals(second)) {
            return FactionRelation.SELF;
        }
        return relations.getOrDefault(new RelationKey(first, second), FactionRelation.NEUTRAL);
    }

    public Map<UUID, FactionRelation> relationsOf(final UUID factionId) {
        final Map<UUID, FactionRelation> result = new HashMap<>();
        for (final Map.Entry<RelationKey, FactionRelation> entry : relations.entrySet()) {
            final UUID other = entry.getKey().other(factionId);
            if (other != null) {
                result.put(other, entry.getValue());
            }
        }
        return result;
    }

    public boolean hasRelationData(final UUID first, final UUID second) {
        return relations.containsKey(new RelationKey(first, second));
    }

    public void addInvite(final Invite invite) {
        invitesByPlayer.computeIfAbsent(invite.getPlayerId(), key -> new ArrayList<>()).add(invite);
    }

    public List<Invite> invites(final UUID playerId) {
        final List<Invite> list = invitesByPlayer.get(playerId);
        if (list == null) {
            return Collections.emptyList();
        }
        final Instant now = Instant.now();
        list.removeIf(invite -> invite.isExpired(now));
        return Collections.unmodifiableList(new ArrayList<>(list));
    }

    public Optional<Invite> invite(final UUID factionId, final UUID playerId) {
        for (final Invite invite : invites(playerId)) {
            if (invite.getFactionId().equals(factionId)) {
                return Optional.of(invite);
            }
        }
        return Optional.empty();
    }

    public void removeInvite(final UUID factionId, final UUID playerId) {
        final List<Invite> list = invitesByPlayer.get(playerId);
        if (list != null) {
            list.removeIf(invite -> invite.getFactionId().equals(factionId));
        }
    }

    public void removeInvitesOf(final UUID playerId) {
        invitesByPlayer.remove(playerId);
    }

    private Map<UUID, FactionMember> membersOfMutable(final UUID factionId) {
        return membersByFaction.computeIfAbsent(factionId, key -> new ConcurrentHashMap<>());
    }

    private static final class RelationKey {
        private final UUID first;
        private final UUID second;

        private RelationKey(final UUID a, final UUID b) {
            if (a.toString().compareTo(b.toString()) <= 0) {
                this.first = a;
                this.second = b;
            } else {
                this.first = b;
                this.second = a;
            }
        }

        private boolean involves(final UUID factionId) {
            return first.equals(factionId) || second.equals(factionId);
        }

        private UUID other(final UUID factionId) {
            if (first.equals(factionId)) {
                return second;
            }
            if (second.equals(factionId)) {
                return first;
            }
            return null;
        }

        @Override
        public boolean equals(final Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof RelationKey)) {
                return false;
            }
            final RelationKey that = (RelationKey) obj;
            return first.equals(that.first) && second.equals(that.second);
        }

        @Override
        public int hashCode() {
            return first.hashCode() * 31 + second.hashCode();
        }
    }
}

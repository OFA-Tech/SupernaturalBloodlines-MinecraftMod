package net.ofatech.supernaturalbloodlines.core.group;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * What the hub may know about the group the viewer is in, and nothing about anybody outside it: the type, the viewer's own place,
 * who leads, how long ago the type was last stamped and the member rows. Never a meter, a consent or a vote.
 *
 * @param viewerRank one of the constants below
 * @param members    at most {@link GroupWire#MAX_MEMBERS}, the leader first
 * @param enabledMask the group kinds the server has switched on (a bit per {@link GroupTypeSet#bit}); the server's own switches, nothing about anybody
 * @param multi       whether the server lets one group hold several kinds
 */
public record GroupView(GroupTypeSet types, boolean hasGroup, byte viewerRank, String leaderName, int sinceDays, List<Row> members, byte fitMask, byte viewerRanks,
        byte enabledMask, boolean multi) {
    public static final byte NOT_IN = 0;
    public static final byte LEADER = 1;
    public static final byte MEMBER = 2;
    public static final byte DAY_WALKER = 3;
    public static final byte ELDER = 4;

    /** One member as the hub draws them: {@code rank} is the page's label key suffix, {@code groupRank} the stored rank. */
    public record Row(String name, String rank, GroupRank groupRank, boolean online, Optional<UUID> id, byte ranks) {
        /** The rank mask of the old shape: a Day Walker is bit 0, an Elder bit 1. */
        public Row(String name, String rank, GroupRank groupRank, boolean online, Optional<UUID> id) {
            this(name, rank, groupRank, online, id, (byte) (groupRank == GroupRank.DAY_WALKER ? RANK_DAY_WALKER : groupRank == GroupRank.ELDER ? RANK_ELDER : 0));
        }
    }

    public static final byte RANK_DAY_WALKER = 1;
    public static final byte RANK_ELDER = 2;

    /** A viewer the server told nothing: in no group and leading no kind (the general page). */
    public static final GroupView NONE = general(GroupTypeSet.single(GroupType.PACK));

    public GroupView {
        members = List.copyOf(members.subList(0, Math.min(members.size(), GroupWire.MAX_MEMBERS)));
    }

    /** A view that says nothing about the server's switches: every kind on, multi-type off. */
    public GroupView(GroupTypeSet types, boolean hasGroup, byte viewerRank, String leaderName, int sinceDays, List<Row> members, byte fitMask, byte viewerRanks) {
        this(types, hasGroup, viewerRank, leaderName, sinceDays, members, fitMask, viewerRanks, (byte) GroupWire.MAX_MASK, false);
    }

    /** The same view with the server's switches: {@code enabledMask} has a bit for each kind that is on. */
    public GroupView withSwitches(int enabledMask, boolean multi) {
        return new GroupView(types, hasGroup, viewerRank, leaderName, sinceDays, members, fitMask, viewerRanks, (byte) enabledMask, multi);
    }

    /** Whether the server has this kind of group switched on. */
    public boolean enabled(GroupType type) {
        return (enabledMask & GroupTypeSet.bit(type)) != 0;
    }

    /** A group of one type that the viewer fits (the shape every earlier build sent). */
    public GroupView(GroupType type, boolean hasGroup, byte viewerRank, String leaderName, int sinceDays, List<Row> members) {
        this(GroupTypeSet.single(type), hasGroup, viewerRank, leaderName, sinceDays, members, (byte) GroupTypeSet.bit(type), (byte) 0);
    }

    /** The main type: the one a single-type group has, what saves, nouns and Reduce motion use. */
    public GroupType type() {
        return types.main();
    }

    /** Whether the viewer personally fits {@code type} (a type outside the set is never fit). */
    public boolean fits(GroupType type) {
        return types.has(type) && (fitMask & GroupTypeSet.bit(type)) != 0;
    }

    /**
     * The same group as one type's page shows it: the main moves to {@code type}, each row's label comes from its own rank of that type and the
     * viewer's rank from theirs. A pack keeps the labels the server sent (wolf ranks); a type outside the set changes nothing.
     */
    public GroupView focus(GroupType type) {
        if (!types.has(type) || type == types.main()) {
            return type == types.main() || !types.has(type) ? this : new GroupView(types.focus(type), hasGroup, viewerRank, leaderName, sinceDays, members, fitMask, viewerRanks, enabledMask, multi);
        }
        byte bit = type == GroupType.CLAN ? RANK_DAY_WALKER : type == GroupType.COVEN ? RANK_ELDER : 0;
        List<Row> rows = members;
        byte viewer = viewerRank;
        if (bit != 0) {
            GroupRank held = type == GroupType.CLAN ? GroupRank.DAY_WALKER : GroupRank.ELDER;
            String word = held.id();
            rows = members.stream().map(r -> r.rank().equals("leader") || r.rank().equals("ally") ? r
                    : new Row(r.name(), (r.ranks() & bit) != 0 ? word : "member", (r.ranks() & bit) != 0 ? held : GroupRank.NONE, r.online(), r.id(), r.ranks())).toList();
            if (viewerRank != LEADER) {
                viewer = (viewerRanks & bit) != 0 ? (type == GroupType.CLAN ? DAY_WALKER : ELDER) : MEMBER;
            }
        }
        return new GroupView(types.focus(type), hasGroup, viewer, leaderName, sinceDays, rows, fitMask, viewerRanks, enabledMask, multi);
    }

    /** A name or a rank longer than the wire allows is cut, never refused. */
    public static String clip(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    /** No group yet: the type is the one the viewer's own kind would found, for the page's hint. */
    public static GroupView none(GroupType kind) {
        return new GroupView(kind, false, NOT_IN, "", 0, List.of());
    }

    /** A viewer in no group who would lead no kind: {@code couldJoin} are the kinds they fit as a member, and the fit mask is empty (see {@link NoGroup}). */
    public static GroupView general(GroupTypeSet couldJoin) {
        return new GroupView(couldJoin, false, NOT_IN, "", 0, List.of(), (byte) 0, (byte) 0);
    }

    /** A viewer in no group: a group needs a type set to hold, and the viewer fits what their own kinds lead. */
    public static GroupView none(GroupTypeSet kinds) {
        return new GroupView(kinds, false, NOT_IN, "", 0, List.of(), (byte) kinds.mask(), (byte) 0);
    }
}

package net.ofatech.supernaturalbloodlines.parts.species.group;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import net.ofatech.supernaturalbloodlines.core.group.GroupRank;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.core.group.circle.Consent;
import net.ofatech.supernaturalbloodlines.core.group.clan.CharterState;
import net.ofatech.supernaturalbloodlines.core.group.coven.VoteKind;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupIndex.BreakerRow;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupIndex.CharterRow;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupIndex.ContestRow;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;

/** One world with a row in every table of the group index, and a text that reads every row back through the public getters. */
final class GroupIndexFixtures {
    static final long T0 = 1_700_000_000_000L;
    static final UUID PACK_LEADER = new UUID(10, 1);
    static final UUID COVEN_LEADER = new UUID(10, 2);
    static final UUID CLAN_LEADER = new UUID(10, 3);
    static final UUID MEMBER = new UUID(20, 1);
    static final UUID ELDER = new UUID(20, 2);
    static final UUID LONER = new UUID(30, 1);
    static final UUID NEW_LEADER = new UUID(10, 4);
    static final List<UUID> PEOPLE = List.of(PACK_LEADER, COVEN_LEADER, CLAN_LEADER, MEMBER, ELDER, LONER, NEW_LEADER);

    private GroupIndexFixtures() {
    }

    static PackIndex packs() {
        PackIndex packs = new PackIndex();
        packs.join(PACK_LEADER, MEMBER);
        packs.join(COVEN_LEADER, ELDER);
        packs.join(CLAN_LEADER, new UUID(20, 3));
        packs.join(NEW_LEADER, new UUID(20, 4));
        return packs;
    }

    static GroupIndex populated() {
        GroupIndex g = new GroupIndex();
        g.seed(packs());
        UUID pack = g.groupOf(PACK_LEADER);
        UUID coven = g.ensure(COVEN_LEADER, GroupType.COVEN, T0 + 10);
        UUID clan = g.ensure(CLAN_LEADER, GroupType.CLAN, T0 + 20);
        UUID mixed = g.ensure(NEW_LEADER, GroupType.PACK, T0 + 30);
        g.setTypes(mixed, GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), T0 + 40);
        g.setTypes(coven, GroupTypeSet.single(GroupType.COVEN), T0 + 50);
        g.setRank(MEMBER, GroupRank.DAY_WALKER);
        g.setRank(ELDER, GroupRank.ELDER);
        g.setChannel(ELDER, 120, T0 + 60, 1000);
        g.setChannel(LONER, 5, T0 + 61, 1000);
        g.setConsent(ELDER, Consent.DAMAGE);
        GroupIndex.Vote vote = g.openVote(coven, VoteKind.SHUN, MEMBER, COVEN_LEADER, T0 + 70, T0 + 5);
        g.ballot(vote, COVEN_LEADER, true);
        g.ballot(vote, ELDER, false);
        g.ban("type:coven", LONER, T0 + 3_600_000L);
        g.ban(clan.toString(), MEMBER, T0 + 7_200_000L);
        g.setCooldown(coven, "election", T0 + 86_400_000L);
        g.setCooldown(pack, "grand_rite", T0 + 43_200_000L);
        g.setCharter(clan, new CharterRow(new UUID(40, 1), Optional.of(CLAN_LEADER), CharterState.HELD, T0 + 1, T0 + 2, Optional.empty(), 0, false));
        g.setContest(clan, new ContestRow(MEMBER, ContestRow.Phase.PENDING, T0 + 3, T0 + 4, 0, 0));
        g.setMark(MEMBER, 7);
        g.setMark(LONER, 20);
        g.setCurse(LONER, T0 + 99_000L);
        g.setBreaker(MEMBER, new BreakerRow(T0 + 123_000L, List.of(T0 + 1_000L, T0 + 2_000L)));
        return g;
    }

    /** Every row the getters can reach, in a fixed order. */
    static String snapshot(GroupIndex g) {
        List<String> out = new ArrayList<>();
        out.add("version>=" + (g.dataVersion() > 0));
        for (UUID leader : new java.util.TreeSet<>(g.leaders())) {
            UUID group = g.existingGroupOf(leader).orElseThrow();
            out.add("group " + leader + " -> " + group + " main=" + g.typeOf(group).id() + " since=" + g.typeSince(group) + " raw=" + g.rawTypeSet(group).map(GroupTypeSet::ids).orElse("-")
                    + " coven=" + g.termOf(group, GroupType.COVEN) + " clan=" + g.termOf(group, GroupType.CLAN) + " pack=" + g.termOf(group, GroupType.PACK));
            out.add("  cooldowns election=" + g.cooldownUntil(group, "election") + " grand_rite=" + g.cooldownUntil(group, "grand_rite"));
            out.add("  charter=" + g.charterOf(group) + " contest=" + g.contestOf(group));
            for (GroupIndex.Vote v : g.openVotes(group)) {
                out.add("  vote " + v.id.toString().length() + " " + v.kind + " " + v.subject + " " + v.caller + " " + v.opened + " " + v.covenSince + " " + v.subjectSince + " " + new TreeMap<>(v.ballots));
            }
        }
        for (UUID p : PEOPLE) {
            StringBuilder s = new StringBuilder("player " + p);
            for (GroupType t : GroupType.values()) {
                s.append(' ').append(t.id()).append('=').append(g.rankOf(p, t).id());
            }
            s.append(" channel=").append(g.channelOf(p)).append(" consent=").append(g.consentOf(p)).append(" mark=").append(g.markOf(p)).append(" curse=").append(g.curseUntil(p))
                    .append(" breaker=").append(g.breakerOf(p)).append(" ban=").append(g.banUntil("type:coven", p));
            out.add(s.toString());
        }
        out.add("marks=" + new TreeMap<>(g.marks()) + " curses=" + new TreeMap<>(g.curses()));
        return String.join("\n", out);
    }
}

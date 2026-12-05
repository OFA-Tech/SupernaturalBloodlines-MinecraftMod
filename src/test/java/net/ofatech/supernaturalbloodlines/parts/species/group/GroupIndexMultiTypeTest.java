package net.ofatech.supernaturalbloodlines.parts.species.group;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.ofatech.supernaturalbloodlines.core.group.GroupRank;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.core.group.coven.VoteKind;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GroupIndexMultiTypeTest {
    private static final UUID A = new UUID(9, 1);
    private static final UUID B = new UUID(9, 2);
    /** The keys a plan 20d build understands. */
    private static final Set<String> KNOWN_BEFORE_20E = Set.of("data_version", "ids", "types", "type_since", "ranks", "channel", "consent", "votes", "bans", "cooldowns",
            "charters", "contests", "marks", "curses", "code_breakers");

    @AfterEach
    void restore() {
        GroupsConfig.override("multi_type_groups", null);
    }

    private static GroupIndex roundTrip(GroupIndex i) {
        return GroupIndex.load(i.save(new CompoundTag(), null), null);
    }

    @Test
    void aLegacyGroupHasNoSetAndReadsAsItsMain() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.COVEN, 5);
        GroupIndex back = roundTrip(g);
        assertTrue(back.rawTypeSet(group).isEmpty());
        assertEquals(GroupTypeSet.single(GroupType.COVEN), back.typeSet(group));
        assertEquals(5, back.termOf(group, GroupType.COVEN));
        assertEquals(GroupType.COVEN, back.typeOf(group));
    }

    @Test
    void aSavedSingleTypeWorldLoadsUnchanged() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.CLAN, 7);
        g.setRank(B, GroupRank.DAY_WALKER);
        CompoundTag saved = g.save(new CompoundTag(), null);
        saved.remove("type_set");
        saved.remove("type_terms");
        GroupIndex back = GroupIndex.load(saved, null);
        assertEquals(group, back.existingGroupOf(A).orElseThrow());
        assertEquals(GroupType.CLAN, back.typeOf(group));
        assertEquals(7, back.typeSince(group));
        assertEquals(GroupRank.DAY_WALKER, back.rankOf(B, GroupType.CLAN));
        assertEquals(GroupTypeSet.single(GroupType.CLAN), back.typeSet(group));
    }

    @Test
    void theSetRoundTripsForEveryMaskAndMain() {
        for (int mask = 1; mask <= 15; mask++) {
            for (GroupType main : GroupType.values()) {
                if ((mask & GroupTypeSet.bit(main)) == 0) {
                    continue;
                }
                GroupIndex g = new GroupIndex();
                UUID group = g.ensure(A, GroupType.PACK, 1);
                GroupTypeSet set = GroupTypeSet.ofMask(mask, main);
                g.setTypes(group, set, 2);
                assertEquals(set, roundTrip(g).typeSet(group), mask + " " + main);
            }
        }
    }

    @Test
    void theTypesRowStaysTheMain() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.PACK, 1);
        g.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), 2);
        CompoundTag saved = g.save(new CompoundTag(), null);
        ListTag types = saved.getList("types", Tag.TAG_COMPOUND);
        assertEquals("pack", types.getCompound(0).getString("value"));
        assertEquals(GroupType.PACK, g.typeOf(group));
    }

    @Test
    void aSetThatLacksItsMainIsIgnored() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.PACK, 1);
        g.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), 2);
        CompoundTag saved = g.save(new CompoundTag(), null);
        saved.getList("types", Tag.TAG_COMPOUND).getCompound(0).putString("value", "coven");
        GroupIndex back = GroupIndex.load(saved, null);
        assertTrue(back.rawTypeSet(group).isEmpty());
        assertEquals(GroupTypeSet.single(GroupType.COVEN), back.typeSet(group));
    }

    @Test
    void aDamagedTermRowCostsOnlyThatRow() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.PACK, 1);
        g.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.CLAN, GroupType.COVEN), 9);
        CompoundTag saved = g.save(new CompoundTag(), null);
        ListTag terms = saved.getList("type_terms", Tag.TAG_COMPOUND);
        terms.getCompound(0).remove("key");
        GroupIndex back = GroupIndex.load(saved, null);
        assertEquals(GroupTypeSet.of(GroupType.PACK, GroupType.CLAN, GroupType.COVEN), back.typeSet(group));
        assertEquals(9, back.typeSince(group));
    }

    @Test
    void aTwentyDBuildKeepsTheNewRowsAsUnknownKeys() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.PACK, 1);
        g.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), 2);
        CompoundTag saved = g.save(new CompoundTag(), null);
        assertFalse(KNOWN_BEFORE_20E.contains("type_set"));
        assertTrue(GroupIndex.knownKeys().containsAll(Set.of("type_set", "type_terms")));
        assertTrue(saved.contains("type_set") && saved.contains("type_terms"));
        assertEquals(GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), roundTrip(roundTrip(g)).typeSet(group));
    }

    @Test
    void termsAreStampedForGainedTypesOnlyAndKeptWhenLost() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.PACK, 1);
        g.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), 10);
        assertEquals(10, g.termOf(group, GroupType.CLAN));
        assertEquals(1, g.termOf(group, GroupType.PACK));
        g.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.CLAN, GroupType.COVEN), 20);
        assertEquals(10, g.termOf(group, GroupType.CLAN), "a type that stays keeps its term");
        assertEquals(20, g.termOf(group, GroupType.COVEN));
        g.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.COVEN), 30);
        assertEquals(10, g.termOf(group, GroupType.CLAN), "a lost type keeps its row");
        g.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), 40);
        assertEquals(40, g.termOf(group, GroupType.CLAN), "a returning type is stamped again");
        assertEquals(40, g.typeSince(group));
    }

    @Test
    void setTypeResetsTheSetToOneType() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.PACK, 1);
        g.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), 2);
        g.setType(group, GroupType.COVEN, 3);
        assertEquals(GroupTypeSet.single(GroupType.COVEN), g.typeSet(group));
        assertEquals(3, g.typeSince(group));
    }

    @Test
    void followKeepsTheSetAndAMergeDropsTheOldGroupsRows() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.PACK, 1);
        g.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), 2);
        g.follow(A, B);
        assertEquals(GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), g.typeSet(g.existingGroupOf(B).orElseThrow()));
        GroupIndex m = new GroupIndex();
        UUID merging = m.ensure(A, GroupType.PACK, 1);
        m.setTypes(merging, GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), 2);
        UUID survivor = m.ensure(B, GroupType.COVEN, 1);
        m.follow(A, B);
        assertEquals(GroupTypeSet.single(GroupType.COVEN), m.typeSet(survivor));
        assertTrue(m.rawTypeSet(merging).isEmpty());
    }

    @Test
    void multiOffReadsTheMainOnlyAndWritesNothing() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.PACK, 1);
        g.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), 2);
        GroupsConfig.override("multi_type_groups", false);
        assertEquals(GroupTypeSet.single(GroupType.PACK), g.typeSet(group));
        assertEquals(GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), g.rawTypeSet(group).orElseThrow());
        GroupsConfig.override("multi_type_groups", null);
        assertEquals(GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), g.typeSet(group));
    }

    @Test
    void aVoteSurvivesTheLoadWhileTheGroupHoldsACovenAndItsTermDidNotMove() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.COVEN, 1);
        g.openVote(group, VoteKind.SHUN, B, A, 10, 2);
        g.setTypes(group, GroupTypeSet.of(GroupType.COVEN, GroupType.CLAN), 20);
        assertEquals(1, roundTrip(g).openVotes(group).size(), "gaining a clan keeps the coven's vote");
        g.setTypes(group, GroupTypeSet.single(GroupType.CLAN), 30);
        assertTrue(roundTrip(g).openVotes(group).isEmpty(), "a group with no coven drops the vote");
    }

    @Test
    void aVoteIsKeptDormantNotDroppedWhileMultiIsOff() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.PACK, 1);
        g.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.COVEN), 5);
        g.openVote(group, VoteKind.SHUN, B, A, 10, 2);
        GroupsConfig.override("multi_type_groups", false);
        assertEquals(1, roundTrip(g).openVotes(group).size());
    }

    @Test
    void ranksOfEveryTypeSurviveASetChange() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.PACK, 1);
        g.setRank(B, GroupRank.DAY_WALKER);
        g.setRank(B, GroupRank.ELDER);
        g.setTypes(group, GroupTypeSet.of(GroupType.CLAN, GroupType.COVEN), 3);
        assertEquals(GroupRank.DAY_WALKER, g.rankOf(B, GroupType.CLAN));
        assertEquals(GroupRank.ELDER, g.rankOf(B, GroupType.COVEN));
    }

    @Test
    void retireDropsTheSetAndTheTerms() {
        GroupIndex g = new GroupIndex();
        UUID group = g.ensure(A, GroupType.PACK, 1);
        g.setTypes(group, GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), 2);
        g.drop(A);
        assertTrue(g.rawTypeSet(group).isEmpty());
        CompoundTag saved = g.save(new CompoundTag(), null);
        assertEquals(0, saved.getList("type_set", Tag.TAG_COMPOUND).size());
        assertEquals(0, saved.getList("type_terms", Tag.TAG_COMPOUND).size());
    }

    @Test
    void theDataVersionIsTwoAfterTheCompactRows() {
        assertEquals(2, GroupIndex.DATA_VERSION);
    }
}

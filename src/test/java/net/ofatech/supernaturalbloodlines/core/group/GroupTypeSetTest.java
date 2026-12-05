package net.ofatech.supernaturalbloodlines.core.group;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class GroupTypeSetTest {
    @Test
    void theBitsArePinned() {
        assertEquals(1, GroupTypeSet.bit(GroupType.PACK));
        assertEquals(2, GroupTypeSet.bit(GroupType.CLAN));
        assertEquals(4, GroupTypeSet.bit(GroupType.COVEN));
        assertEquals(8, GroupTypeSet.bit(GroupType.BROTHERHOOD));
    }

    @Test
    void orderedPutsTheMainFirstThenTheFixedOrder() {
        GroupTypeSet s = GroupTypeSet.of(GroupType.COVEN, GroupType.PACK, GroupType.CLAN);
        assertEquals(List.of(GroupType.COVEN, GroupType.PACK, GroupType.CLAN), s.ordered());
    }

    @Test
    void aSetMustHoldItsMain() {
        assertThrows(IllegalArgumentException.class, () -> GroupTypeSet.ofMask(1, GroupType.CLAN));
    }

    @Test
    void aMaskOfZeroOrAboveFifteenIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> GroupTypeSet.ofMask(0, GroupType.PACK));
        assertThrows(IllegalArgumentException.class, () -> GroupTypeSet.ofMask(16, GroupType.PACK));
    }

    @Test
    void idsRoundTrip() {
        GroupTypeSet s = GroupTypeSet.of(GroupType.CLAN, GroupType.PACK, GroupType.COVEN);
        assertEquals("pack,clan,coven", s.ids());
        assertEquals(s, GroupTypeSet.parse(s.ids(), GroupType.CLAN).orElseThrow());
    }

    @Test
    void anUnknownIdIsSkippedAndTheRestKept() {
        assertEquals(GroupTypeSet.of(GroupType.PACK, GroupType.CLAN), GroupTypeSet.parse("pack,flock,clan", GroupType.PACK).orElseThrow());
        assertTrue(GroupTypeSet.parse("flock", GroupType.PACK).isEmpty());
    }

    @Test
    void aStaleRowWithoutTheMainIsIgnored() {
        assertTrue(GroupTypeSet.parse("pack,clan", GroupType.COVEN).isEmpty());
    }

    @Test
    void focusChangesOnlyTheMainAndOnlyToAMember() {
        GroupTypeSet s = GroupTypeSet.of(GroupType.PACK, GroupType.CLAN);
        assertEquals(GroupType.CLAN, s.focus(GroupType.CLAN).main());
        assertEquals(s.mask(), s.focus(GroupType.CLAN).mask());
        assertEquals(s, s.focus(GroupType.COVEN));
    }

    @Test
    void aSingleSetHasOneType() {
        GroupTypeSet s = GroupTypeSet.single(GroupType.COVEN);
        assertFalse(s.multi());
        assertEquals(List.of(GroupType.COVEN), s.ordered());
    }

    @Test
    void equalityIgnoresInsertionOrder() {
        assertEquals(GroupTypeSet.of(GroupType.PACK, GroupType.CLAN, GroupType.COVEN), GroupTypeSet.of(GroupType.PACK, GroupType.COVEN, GroupType.CLAN));
        assertFalse(GroupTypeSet.of(GroupType.PACK, GroupType.CLAN).equals(GroupTypeSet.of(GroupType.CLAN, GroupType.PACK)));
    }

    @Test
    void withoutDropsOneAndMovesTheMainOnlyWhenItWasTheOneDropped() {
        GroupTypeSet s = GroupTypeSet.of(GroupType.PACK, GroupType.CLAN, GroupType.COVEN);
        assertEquals(GroupType.PACK, s.without(GroupType.CLAN).main());
        assertFalse(s.without(GroupType.CLAN).has(GroupType.CLAN));
        assertEquals(GroupType.CLAN, s.without(GroupType.PACK).main());
        assertEquals(GroupTypeSet.single(GroupType.PACK), GroupTypeSet.single(GroupType.PACK).without(GroupType.PACK));
    }

    @Test
    void everyMaskFromOneToFifteenIsAValidSetForEachOfItsMembersAsMain() {
        for (int mask = 1; mask <= 15; mask++) {
            for (GroupType t : GroupType.values()) {
                if ((mask & GroupTypeSet.bit(t)) != 0) {
                    GroupTypeSet s = GroupTypeSet.ofMask(mask, t);
                    assertEquals(t, s.ordered().get(0));
                    assertEquals(Integer.bitCount(mask), s.ordered().size());
                    assertEquals(s, GroupTypeSet.parse(s.ids(), t).orElseThrow());
                }
            }
        }
    }
}

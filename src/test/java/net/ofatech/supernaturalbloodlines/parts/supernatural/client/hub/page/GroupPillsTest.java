package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;
import org.junit.jupiter.api.Test;

class GroupPillsTest {
    private static GroupView view(GroupTypeSet set, boolean hasGroup, int fit) {
        return new GroupView(set, hasGroup, GroupView.MEMBER, "L", 0, List.of(), (byte) fit, (byte) 0);
    }

    private static final GroupTypeSet PACK_CLAN_COVEN = GroupTypeSet.of(GroupType.PACK, GroupType.CLAN, GroupType.COVEN);

    @Test
    void aSingleTypeAndAViewerInNoGroupHaveNoPills() {
        assertTrue(GroupPills.pills(view(GroupTypeSet.single(GroupType.CLAN), true, 2)).isEmpty());
        assertTrue(GroupPills.pills(view(PACK_CLAN_COVEN, false, 7)).isEmpty());
        assertTrue(GroupPills.tooltipTypes(view(PACK_CLAN_COVEN, false, 7)).isEmpty());
    }

    @Test
    void aMixedGroupHasThePillsMainFirst() {
        assertEquals(List.of(GroupType.COVEN, GroupType.PACK, GroupType.CLAN), GroupPills.pills(view(GroupTypeSet.of(GroupType.COVEN, GroupType.PACK, GroupType.CLAN), true, 7)));
        assertEquals(GroupPills.pills(view(PACK_CLAN_COVEN, true, 7)), GroupPills.tooltipTypes(view(PACK_CLAN_COVEN, true, 7)));
    }

    @Test
    void theSelectionDefaultsToTheMainAndFallsBackWhenItsTypeLeaves() {
        GroupView v = view(PACK_CLAN_COVEN, true, 7);
        assertEquals(GroupType.PACK, GroupPills.selection(v, null));
        assertEquals(GroupType.CLAN, GroupPills.selection(v, GroupType.CLAN));
        assertEquals(GroupType.PACK, GroupPills.selection(view(GroupTypeSet.of(GroupType.PACK, GroupType.COVEN), true, 5), GroupType.CLAN));
    }

    @Test
    void aPillForATypeTheViewerDoesNotFitIsDimmedAndItsPageIsOneLine() {
        GroupView witchInAHereticsGroup = view(GroupTypeSet.of(GroupType.CLAN, GroupType.COVEN), true, GroupTypeSet.bit(GroupType.COVEN));
        assertTrue(GroupPills.dimmed(witchInAHereticsGroup, GroupType.CLAN));
        assertFalse(GroupPills.dimmed(witchInAHereticsGroup, GroupType.COVEN));
        assertTrue(GroupPills.unfit(witchInAHereticsGroup, GroupType.CLAN));
        assertFalse(GroupPills.unfit(witchInAHereticsGroup, GroupType.COVEN));
        assertFalse(GroupPills.unfit(view(GroupTypeSet.single(GroupType.CLAN), true, 0), null), "a single-type page is never replaced");
    }

    @Test
    void thePillRowFitsItsRectangle() {
        for (int avail : new int[] {60, 100, 180, 400}) {
            List<Integer> w = GroupPills.widths(List.of(60, 50, 80, 70), avail, 3);
            assertTrue(w.stream().mapToInt(i -> i).sum() + 9 <= Math.max(avail, 4 + 9), "avail " + avail + " widths " + w);
        }
        assertEquals(List.of(60, 50), GroupPills.widths(List.of(60, 50), 200, 3));
    }
}
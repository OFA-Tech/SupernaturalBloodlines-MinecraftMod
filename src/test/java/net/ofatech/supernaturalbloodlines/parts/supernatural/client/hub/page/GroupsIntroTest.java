package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;
import net.ofatech.supernaturalbloodlines.core.group.GroupWire;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import org.junit.jupiter.api.Test;

class GroupsIntroTest {
    private static final GroupView ALL_ON = GroupView.none(GroupType.PACK).withSwitches(GroupWire.MAX_MASK, false);

    private static GroupView only(GroupType... on) {
        int mask = 0;
        for (GroupType t : on) {
            mask |= GroupTypeSet.bit(t);
        }
        return GroupView.none(GroupType.PACK).withSwitches(mask, false);
    }

    @Test
    void aTypeWhoseModIsAbsentIsLeftOut() {
        assertEquals(List.of(GroupType.PACK, GroupType.CLAN, GroupType.COVEN, GroupType.BROTHERHOOD), GroupsIntro.types(true, true, ALL_ON));
        assertEquals(List.of(GroupType.CLAN, GroupType.COVEN, GroupType.BROTHERHOOD), GroupsIntro.types(true, false, ALL_ON));
        assertEquals(List.of(GroupType.PACK), GroupsIntro.types(false, true, ALL_ON));
        assertEquals(List.of(), GroupsIntro.types(false, false, ALL_ON));
    }

    @Test
    void aTypeTheServerSwitchedOffIsLeftOut() {
        GroupView noClan = only(GroupType.PACK, GroupType.COVEN, GroupType.BROTHERHOOD);
        assertEquals(List.of(GroupType.PACK, GroupType.COVEN, GroupType.BROTHERHOOD), GroupsIntro.types(true, true, noClan));
        assertEquals(List.of(GroupType.PACK), GroupsIntro.types(true, true, only(GroupType.PACK)));
        assertEquals(List.of(), GroupsIntro.types(true, true, only()));
    }

    @Test
    void aTypeMustBeBothInstalledAndSwitchedOn() {
        GroupView packOnly = only(GroupType.PACK);
        assertEquals(List.of(), GroupsIntro.types(true, false, packOnly), "pack is on but Werewolves is absent");
        assertEquals(List.of(), GroupsIntro.types(false, true, only(GroupType.CLAN)), "clan is on but Vampirism is absent");
    }

    @Test
    void theViewerFitsWhatTheirKindsFitAndNothingElse() {
        GroupView human = GroupView.none(GroupTypeSet.of(GroupType.BROTHERHOOD, GroupType.PACK));
        assertEquals(List.of(GroupType.PACK, GroupType.BROTHERHOOD), GroupsIntro.fits(human, GroupsIntro.types(true, true, ALL_ON)));
        assertEquals(List.of(GroupType.BROTHERHOOD), GroupsIntro.fits(human, GroupsIntro.types(true, false, ALL_ON)), "no pack to join without Werewolves");
    }

    @Test
    void theGroupTabHidesWhenThePartThatOwnsGroupsIsOff() {
        HubPage.Context c = new HubPage.Context(net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace.HUMAN, java.util.Optional.empty(), false, false);
        assertTrue(HubPage.PACK.visible(c));
        HubPage.useGroups(() -> false);
        try {
            assertEquals(false, HubPage.PACK.visible(c));
        } finally {
            HubPage.useGroups(null);
        }
    }
}

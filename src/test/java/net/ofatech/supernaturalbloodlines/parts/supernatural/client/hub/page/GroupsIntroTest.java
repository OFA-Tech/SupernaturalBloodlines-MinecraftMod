package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import org.junit.jupiter.api.Test;

class GroupsIntroTest {
    @Test
    void aTypeWhoseModIsAbsentIsLeftOut() {
        assertEquals(List.of(GroupType.PACK, GroupType.CLAN, GroupType.COVEN, GroupType.BROTHERHOOD), GroupsIntro.types(true, true));
        assertEquals(List.of(GroupType.CLAN, GroupType.COVEN, GroupType.BROTHERHOOD), GroupsIntro.types(true, false));
        assertEquals(List.of(GroupType.PACK), GroupsIntro.types(false, true));
        assertEquals(List.of(), GroupsIntro.types(false, false));
    }

    @Test
    void theViewerFitsWhatTheirKindsFitAndNothingElse() {
        GroupView human = GroupView.none(GroupTypeSet.of(GroupType.BROTHERHOOD, GroupType.PACK));
        assertEquals(List.of(GroupType.PACK, GroupType.BROTHERHOOD), GroupsIntro.fits(human, GroupsIntro.types(true, true)));
        assertEquals(List.of(GroupType.BROTHERHOOD), GroupsIntro.fits(human, GroupsIntro.types(true, false)), "no pack to join without Werewolves");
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

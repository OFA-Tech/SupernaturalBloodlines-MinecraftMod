package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.ofatech.supernaturalbloodlines.core.group.GroupIcons;
import net.ofatech.supernaturalbloodlines.core.group.GroupRank;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HubSocial;
import org.junit.jupiter.api.Test;

class GroupLabelsTest {
    private static String key(Component c) {
        return ((TranslatableContents) c.getContents()).getKey();
    }

    private static final List<HubSocial.Member> ROWS = List.of(new HubSocial.Member("Dev", "leader", true), new HubSocial.Member("Rowan", "member", true));

    @Test
    void aLeaderIsNeverOfferedLeave() {
        assertFalse(GroupLabels.mayLeave(ROWS, "Dev"), "the server refuses a leader's leave, so the page must not offer it");
        assertTrue(GroupLabels.mayLeave(ROWS, "Rowan"));
        assertFalse(GroupLabels.mayLeave(List.of(), "Dev"), "nobody in a group, nothing to leave");
    }

    @Test
    void theSharedButtonsAlwaysTypeGroup() {
        // /pack does not exist in a world without Werewolves, and a pack's shared actions are the group tree's
        assertEquals("group", GroupLabels.root(GroupView.NONE));
        for (GroupType type : GroupType.values()) {
            assertEquals("group", GroupLabels.root(new GroupView(type, true, GroupView.MEMBER, "L", 0, List.of())), type.name());
        }
    }

    @Test
    void aProfileSaysItsOwnTypeNotTheViewers() {
        assertEquals("supernaturalbloodlines.hub.profile.fact.pack", key(GroupLabels.t(GroupType.PACK, "supernaturalbloodlines.hub.profile.fact.pack", "fact_pack")));
        assertEquals("supernaturalbloodlines.hub.group.fact_pack.clan", key(GroupLabels.t(GroupType.CLAN, "supernaturalbloodlines.hub.profile.fact.pack", "fact_pack")));
        assertEquals("supernaturalbloodlines.hub.group.fact_pack_days.brotherhood", key(GroupLabels.t(GroupType.BROTHERHOOD, "x", "fact_pack_days")));
    }

    @Test
    void aGroupMemberOfAPackKeepsThePackWords() {
        GroupView pack = new GroupView(GroupType.PACK, true, GroupView.MEMBER, "L", 0, List.of());
        assertEquals("supernaturalbloodlines.hub.pack.title", key(GroupLabels.t(pack, "supernaturalbloodlines.hub.pack.title", "title")));
        GroupView coven = new GroupView(GroupType.COVEN, true, GroupView.MEMBER, "L", 0, List.of());
        assertEquals("supernaturalbloodlines.hub.group.title.coven", key(GroupLabels.t(coven, "supernaturalbloodlines.hub.pack.title", "title")));
    }

    private static final GroupView VISITOR = GroupView.general(net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet.single(GroupType.PACK));

    @Test
    void aViewerWhoWouldLeadNoKindGetsTheGeneralTabAndPage() {
        assertTrue(GroupLabels.general(VISITOR));
        assertTrue(GroupLabels.general(GroupView.NONE), "before the server has said anything");
        assertEquals("supernaturalbloodlines.hub.group.noun.none", GroupLabels.tabKey(VISITOR));
        assertEquals("groups", GroupIcons.forView(VISITOR, 0, false));
        assertEquals("none", GroupLabels.slot(VISITOR));
        assertTrue(GroupLabels.active(VISITOR) && GroupLabels.neutral(VISITOR));
    }

    @Test
    void aViewerWithNoGroupWhoWouldLeadAKindGetsThatKindsTabIconAndPage() {
        String[] nouns = {"supernaturalbloodlines.hub.page.pack", "supernaturalbloodlines.hub.group.noun.clan", "supernaturalbloodlines.hub.group.noun.coven",
                "supernaturalbloodlines.hub.group.noun.brotherhood"};
        for (GroupType type : GroupType.values()) {
            GroupView mine = GroupView.none(type);
            assertFalse(GroupLabels.general(mine), type.name());
            assertEquals(nouns[type.ordinal()], GroupLabels.tabKey(mine), type.name());
            assertEquals(type.id(), GroupIcons.forView(mine, 0, false), type.name());
            assertEquals(type.id(), GroupLabels.slot(mine), type.name());
            assertEquals(type != GroupType.PACK, GroupLabels.active(mine), "only a pack keeps the wolf page: " + type);
            assertEquals(type != GroupType.PACK, GroupLabels.unfounded(mine), "a page of a group they are not in shows no rank: " + type);
        }
    }

    @Test
    void aGroupMemberOrLeaderKeepsTheirGroupsOwnTabWhateverTheyAre() {
        GroupView inPack = new GroupView(GroupType.PACK, true, GroupView.MEMBER, "L", 0, List.of());
        assertFalse(GroupLabels.general(inPack));
        assertEquals("supernaturalbloodlines.hub.page.pack", GroupLabels.tabKey(inPack));
        GroupView inCoven = new GroupView(GroupType.COVEN, true, GroupView.MEMBER, "L", 0, List.of());
        assertEquals("supernaturalbloodlines.hub.group.noun.coven", GroupLabels.tabKey(inCoven));
        assertEquals("coven", GroupIcons.forView(inCoven, 0, false));
        assertFalse(GroupLabels.unfounded(inCoven), "a member sees their own rank");
        GroupView leader = new GroupView(GroupType.CLAN, false, GroupView.LEADER, "", 0, List.of());
        assertFalse(GroupLabels.general(leader), "someone who could found a group is a leader, not a visitor");
    }

    @Test
    void theGeneralPageUsesTheNeutralWords() {
        assertEquals("none", GroupLabels.slot(VISITOR));
        assertEquals("clan", GroupLabels.slot(GroupView.none(GroupType.CLAN)));
        assertFalse(GroupLabels.active(GroupView.none(GroupType.PACK)), "a wolf with no group sees the pack page as before");
    }

    @Test
    void theRowsOfTheViewKeepTheirOrderForTheLedger() {
        GroupView v = new GroupView(GroupType.CLAN, true, GroupView.LEADER, "Dev", 1, List.of(
                new GroupView.Row("Dev", "leader", GroupRank.NONE, true, java.util.Optional.empty()),
                new GroupView.Row("Rowan", "day_walker", GroupRank.DAY_WALKER, true, java.util.Optional.empty())));
        assertEquals(List.of("Dev", "Rowan"), GroupLabels.members(v).stream().map(HubSocial.Member::name).toList());
    }
}

package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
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

    private static final GroupView NOBODY = GroupView.none(GroupType.PACK);

    @Test
    void aNonWolfInNoGroupGetsTheGeneralTabAndPage() {
        // a human, a vampire, a slime: the view is none whatever type their kind would found, and the pack is not theirs
        for (GroupType type : GroupType.values()) {
            GroupView none = GroupView.none(type);
            assertTrue(GroupLabels.general(none, false), type.name());
            assertEquals("supernaturalbloodlines.hub.group.noun.none", GroupLabels.tabKey(none, false), type.name());
            assertEquals("groups", GroupLabels.iconFor(none, false, "pack"), type.name());
        }
    }

    @Test
    void aWerewolfInNoGroupKeepsThePackTabAndThePaw() {
        assertFalse(GroupLabels.general(NOBODY, true));
        assertEquals("supernaturalbloodlines.hub.page.pack", GroupLabels.tabKey(NOBODY, true));
        assertEquals("pack", GroupLabels.iconFor(NOBODY, true, "pack"));
    }

    @Test
    void aGroupMemberOrLeaderKeepsTheirGroupsOwnTabWhateverTheyAre() {
        GroupView inPack = new GroupView(GroupType.PACK, true, GroupView.MEMBER, "L", 0, List.of());
        assertFalse(GroupLabels.general(inPack, false));
        assertEquals("supernaturalbloodlines.hub.page.pack", GroupLabels.tabKey(inPack, false));
        GroupView inCoven = new GroupView(GroupType.COVEN, true, GroupView.MEMBER, "L", 0, List.of());
        assertEquals("supernaturalbloodlines.hub.group.noun.coven", GroupLabels.tabKey(inCoven, false));
        assertEquals("coven", GroupLabels.iconFor(inCoven, false, "coven"));
        GroupView leader = new GroupView(GroupType.CLAN, false, GroupView.LEADER, "", 0, List.of());
        assertFalse(GroupLabels.general(leader, false), "someone who could found a group is a leader, not a visitor");
    }

    @Test
    void theGeneralPageUsesTheNeutralWords() {
        assertEquals("none", GroupLabels.slot(GroupView.none(GroupType.BROTHERHOOD), false));
        assertEquals("none", GroupLabels.slot(NOBODY, false), "a pack-kind viewer who is no wolf reads the neutral words too");
        assertEquals("pack", GroupLabels.slot(NOBODY, true));
        assertTrue(GroupLabels.active(NOBODY, false));
        assertFalse(GroupLabels.active(NOBODY, true), "a wolf with no group sees the pack page as before");
    }

    @Test
    void theRowsOfTheViewKeepTheirOrderForTheLedger() {
        GroupView v = new GroupView(GroupType.CLAN, true, GroupView.LEADER, "Dev", 1, List.of(
                new GroupView.Row("Dev", "leader", GroupRank.NONE, true, java.util.Optional.empty()),
                new GroupView.Row("Rowan", "day_walker", GroupRank.DAY_WALKER, true, java.util.Optional.empty())));
        assertEquals(List.of("Dev", "Rowan"), GroupLabels.members(v).stream().map(HubSocial.Member::name).toList());
    }
}

package net.ofatech.supernaturalbloodlines.core.wheel;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.group.GroupIcons;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypes.Leader;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;
import net.ofatech.supernaturalbloodlines.core.group.NoGroup;
import org.junit.jupiter.api.Test;

/** The wheel's Supernatural category shows the Groups tab's icon: the same rule, from the same view, at the same tick and Reduce motion. */
class WheelGroupIconTest {
    private static GroupView noGroup(Species s, boolean vampire, boolean werewolf, boolean hunter, boolean humanLike) {
        return NoGroup.view(new Leader(s, vampire, werewolf, hunter, humanLike), false, GroupTypeSet.ALL, true, true);
    }

    private static String wheel(GroupView v, long tick, boolean reduce) {
        return WheelIcons.category(PowerSource.BLOODLINE, v, tick, reduce).sprite();
    }

    private static void sameAsTheTab(GroupView v, String expected, long tick, boolean reduce) {
        assertEquals(expected, wheel(v, tick, reduce));
        assertEquals(GroupIcons.forView(v, tick, reduce), wheel(v, tick, reduce), "the wheel must read the tab's own function");
    }

    @Test
    void aWerewolfInAPackShowsThePack() {
        sameAsTheTab(new GroupView(net.ofatech.supernaturalbloodlines.core.group.GroupType.PACK, true, GroupView.MEMBER, "L", 0, java.util.List.of()), "pack", 0, false);
    }

    @Test
    void aVampireWithNoGroupShowsTheClan() {
        sameAsTheTab(noGroup(Species.NONE, true, false, false, true), "clan", 0, false);
        sameAsTheTab(noGroup(Species.NONE, true, false, false, true), "clan", 400, false);
    }

    @Test
    void aWitchShowsTheCoven() {
        sameAsTheTab(noGroup(Species.WITCH, false, false, false, true), "coven", 0, false);
    }

    @Test
    void aHunterAndAPlainHumanShowTheBrotherhood() {
        sameAsTheTab(noGroup(Species.NONE, false, false, true, true), "brotherhood", 0, false);
        sameAsTheTab(noGroup(Species.NONE, false, false, false, true), "brotherhood", 0, false);
    }

    @Test
    void aHybridCyclesPackAndClanEveryTwoSeconds() {
        GroupView hybrid = noGroup(Species.HYBRID, false, false, false, true);
        sameAsTheTab(hybrid, "pack", 0, false);
        sameAsTheTab(hybrid, "pack", 39, false);
        sameAsTheTab(hybrid, "clan", 40, false);
        sameAsTheTab(hybrid, "pack", 80, false);
    }

    @Test
    void reduceMotionHoldsTheMainType() {
        GroupView hybrid = noGroup(Species.HYBRID, false, false, false, true);
        sameAsTheTab(hybrid, "pack", 40, true);
    }

    @Test
    void aPlayerWhoWouldLeadNoKindKeepsTheNeutralGroupsIcon() {
        sameAsTheTab(noGroup(Species.NONE, false, false, false, false), "groups", 0, false);
        sameAsTheTab(GroupView.NONE, "groups", 40, false);
    }
}

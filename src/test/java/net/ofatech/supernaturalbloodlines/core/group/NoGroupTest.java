package net.ofatech.supernaturalbloodlines.core.group;

import static net.ofatech.supernaturalbloodlines.core.group.GroupType.BROTHERHOOD;
import static net.ofatech.supernaturalbloodlines.core.group.GroupType.CLAN;
import static net.ofatech.supernaturalbloodlines.core.group.GroupType.COVEN;
import static net.ofatech.supernaturalbloodlines.core.group.GroupType.PACK;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypes.Leader;
import org.junit.jupiter.api.Test;

/** The kind a player in no group would lead is the one their tab, icon and page show (R476). */
class NoGroupTest {
    private static final int ALL = GroupTypeSet.ALL;

    private static GroupView of(Leader l, boolean founder) {
        return NoGroup.view(l, founder, ALL, true, true);
    }

    private static Leader leader(Species s, boolean vampire, boolean werewolf, boolean hunter) {
        return new Leader(s, vampire, werewolf, hunter, true);
    }

    @Test
    void aVampireWithNoClanSeesTheClan() {
        GroupView v = of(leader(Species.NONE, true, false, false), true);
        assertFalse(NoGroup.general(v));
        assertEquals(GroupTypeSet.single(CLAN), v.types());
        assertEquals(GroupView.LEADER, v.viewerRank(), "a vampire may found a clan by inviting");
        assertTrue(v.fits(CLAN));
        assertFalse(v.hasGroup());
    }

    @Test
    void aWitchSeesACovenAndAHunterOrAHumanABrotherhood() {
        assertEquals(GroupTypeSet.single(COVEN), of(leader(Species.WITCH, false, false, false), true).types());
        assertEquals(GroupTypeSet.single(BROTHERHOOD), of(leader(Species.NONE, false, false, true), true).types());
        GroupView human = of(leader(Species.NONE, false, false, false), false);
        assertEquals(GroupTypeSet.single(BROTHERHOOD), human.types());
        assertEquals(GroupView.NOT_IN, human.viewerRank(), "a plain human leads a brotherhood in name; the server says whether they may found it");
        assertFalse(NoGroup.general(human));
    }

    @Test
    void aWerewolfSeesThePackAndAHybridAllItsKinds() {
        assertEquals(GroupTypeSet.single(PACK), of(leader(Species.NONE, false, true, false), false).types());
        GroupView hybrid = of(leader(Species.HYBRID, false, false, false), false);
        assertEquals(GroupTypeSet.of(PACK, CLAN), hybrid.types());
        assertEquals(PACK, hybrid.type());
        GroupView tribrid = of(leader(Species.TRIBRID, false, false, false), false);
        assertEquals(GroupTypeSet.of(PACK, CLAN, COVEN), tribrid.types());
        assertEquals(GroupTypeSet.of(COVEN, CLAN), of(leader(Species.HERETIC, false, false, false), false).types());
        GroupTypeSet witchHunter = of(leader(Species.WITCH, false, false, true), false).types();
        assertTrue(witchHunter.has(COVEN) && witchHunter.has(BROTHERHOOD) && !witchHunter.has(PACK));
    }

    @Test
    void multiTypeOffKeepsOnlyTheMainType() {
        GroupView hybrid = NoGroup.view(leader(Species.HYBRID, false, false, false), false, ALL, true, false);
        assertEquals(GroupTypeSet.single(PACK), hybrid.types());
    }

    @Test
    void aRaceWithNoKindOfItsOwnKeepsTheGeneralPage() {
        GroupView v = of(new Leader(Species.NONE, false, false, false, false), false);
        assertTrue(NoGroup.general(v), "no pack by nature, nothing to lead");
        assertEquals(0, v.fitMask());
        assertTrue(v.types().has(PACK), "the general page still names the pack a visitor could join");
    }

    @Test
    void aKindTheServerHasOffOrWhoseModIsAbsentIsNotShown() {
        int noClans = ALL & ~GroupTypeSet.bit(CLAN);
        assertTrue(NoGroup.general(NoGroup.view(leader(Species.NONE, true, false, false), true, noClans, true, true)), "clans off: the vampire has nothing to lead");
        GroupView heretic = NoGroup.view(leader(Species.HERETIC, false, false, false), false, noClans, true, true);
        assertEquals(GroupTypeSet.single(COVEN), heretic.types());
        int noCoven = ALL & ~GroupTypeSet.bit(COVEN);
        GroupView moved = NoGroup.view(leader(Species.HERETIC, false, false, false), false, noCoven, true, true);
        assertEquals(GroupTypeSet.single(CLAN), moved.types(), "the main moves to a kind that is left");
        assertEquals(CLAN, moved.type());
        GroupView noWolves = NoGroup.view(leader(Species.NONE, false, true, false), false, ALL, false, true);
        assertTrue(NoGroup.general(noWolves), "a pack needs Werewolves");
        assertEquals(GroupTypeSet.single(CLAN), NoGroup.view(leader(Species.HYBRID, false, false, false), false, ALL, false, true).types());
    }

    @Test
    void theViewNamesNobodyElse() {
        GroupView v = of(leader(Species.NONE, true, false, false), true);
        assertTrue(v.members().isEmpty());
        assertEquals("", v.leaderName());
        assertEquals(0, v.viewerRanks());
    }
}

package net.ofatech.supernaturalbloodlines.core.group;

import static net.ofatech.supernaturalbloodlines.core.group.GroupType.BROTHERHOOD;
import static net.ofatech.supernaturalbloodlines.core.group.GroupType.CLAN;
import static net.ofatech.supernaturalbloodlines.core.group.GroupType.COVEN;
import static net.ofatech.supernaturalbloodlines.core.group.GroupType.PACK;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypes.Leader;
import org.junit.jupiter.api.Test;

class GroupKindsTest {
    private static GroupTypeSet fits(Species s, boolean vampire, boolean werewolf, boolean hunter) {
        return GroupKinds.fitsOf(new Leader(s, vampire, werewolf, hunter, true));
    }

    @Test
    void everybodyFitsAPack() {
        for (Species s : Species.values()) {
            assertTrue(fits(s, false, false, false).has(PACK), s.toString());
        }
        assertTrue(GroupKinds.fitsOf(new Leader(Species.NONE, false, false, false, false)).has(PACK));
    }

    @Test
    void aVampireFitsAClanNotACoven() {
        GroupTypeSet f = fits(Species.NONE, true, false, false);
        assertTrue(f.has(CLAN));
        assertFalse(f.has(COVEN));
        assertFalse(f.has(BROTHERHOOD));
    }

    @Test
    void aHybridFitsAClanNotACovenAndATribridAllThree() {
        GroupTypeSet h = fits(Species.HYBRID, false, false, false);
        assertTrue(h.has(CLAN));
        assertFalse(h.has(COVEN));
        GroupTypeSet t = fits(Species.TRIBRID, false, false, false);
        assertTrue(t.has(CLAN) && t.has(COVEN) && t.has(PACK));
    }

    @Test
    void aWitchFitsACovenNotAClanAndAHereticBoth() {
        GroupTypeSet w = fits(Species.WITCH, false, false, false);
        assertTrue(w.has(COVEN));
        assertFalse(w.has(CLAN));
        GroupTypeSet h = fits(Species.HERETIC, false, false, false);
        assertTrue(h.has(COVEN) && h.has(CLAN));
    }

    @Test
    void aHumanAndAHunterFitABrotherhoodAndAWitchHunterBothCovenAndBrotherhood() {
        assertTrue(fits(Species.NONE, false, false, false).has(BROTHERHOOD));
        assertTrue(fits(Species.NONE, false, false, true).has(BROTHERHOOD));
        assertFalse(fits(Species.NONE, false, false, true).has(COVEN));
        GroupTypeSet wh = fits(Species.WITCH, false, false, true);
        assertTrue(wh.has(COVEN) && wh.has(BROTHERHOOD));
        assertTrue(fits(Species.POTENTIAL, false, false, false).has(BROTHERHOOD));
        assertTrue(fits(Species.HUNTER_OF_THE_FIVE, false, false, false).has(BROTHERHOOD));
    }

    @Test
    void aWerewolfFitsOnlyAPack() {
        GroupTypeSet f = fits(Species.NONE, false, true, false);
        assertFalse(f.has(CLAN) || f.has(COVEN) || f.has(BROTHERHOOD));
    }

    @Test
    void aRaceWithNoKindFitsOnlyAPack() {
        Leader none = new Leader(Species.NONE, false, false, false, false);
        assertTrue(GroupKinds.noKind(none));
        GroupTypeSet f = GroupKinds.fitsOf(none);
        assertFalse(f.multi());
        assertTrue(f.has(PACK));
    }

    @Test
    void aVampireFactFromARaceIsAClan() {
        Leader bloodfiend = new Leader(Species.NONE, true, false, false, false);
        assertTrue(GroupKinds.clanLike(bloodfiend));
        assertFalse(GroupKinds.noKind(bloodfiend));
    }
}

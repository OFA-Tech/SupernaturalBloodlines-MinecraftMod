package net.ofatech.supernaturalbloodlines.core.group;

import static net.ofatech.supernaturalbloodlines.core.group.GroupType.BROTHERHOOD;
import static net.ofatech.supernaturalbloodlines.core.group.GroupType.CLAN;
import static net.ofatech.supernaturalbloodlines.core.group.GroupType.COVEN;
import static net.ofatech.supernaturalbloodlines.core.group.GroupType.PACK;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypes.Fit;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypes.Leader;
import org.junit.jupiter.api.Test;

class GroupTypesSetTest {
    private static Leader l(Species s, boolean vampire, boolean werewolf, boolean hunter) {
        return new Leader(s, vampire, werewolf, hunter, true);
    }

    /** Today's single-type answer before plan 20e, kept as the reference. */
    private static GroupType before(Leader l) {
        if (l.werewolf() || l.species().hybridType()) {
            return PACK;
        }
        if (l.hunter()) {
            return BROTHERHOOD;
        }
        if (l.vampire() && switch (l.species()) {
            case NONE, ORIGINAL, AUGUSTINE, SIPHONER -> true;
            default -> false;
        }) {
            return CLAN;
        }
        if (l.species() == Species.NONE && l.humanLike()) {
            return BROTHERHOOD;
        }
        return COVEN;
    }

    private static final boolean[] BOOLS = {false, true};

    @Test
    void theMainIsAlwaysInTheSet() {
        int rows = 0;
        for (Species s : Species.values()) {
            for (boolean v : BOOLS) {
                for (boolean w : BOOLS) {
                    for (boolean h : BOOLS) {
                        for (boolean human : BOOLS) {
                            Leader l = new Leader(s, v, w, h, human);
                            GroupTypeSet set = GroupTypes.setOf(l);
                            assertEquals(GroupTypes.of(l), set.main(), l.toString());
                            assertTrue(set.has(set.main()));
                            rows++;
                        }
                    }
                }
            }
        }
        assertEquals(11 * 16, rows);
    }

    @Test
    void theMainIsTheOneOfTodayExceptTheCornersR331Names() {
        Set<String> differing = new HashSet<>();
        for (Species s : Species.values()) {
            for (boolean v : BOOLS) {
                for (boolean w : BOOLS) {
                    for (boolean h : BOOLS) {
                        for (boolean human : BOOLS) {
                            Leader l = new Leader(s, v, w, h, human);
                            GroupType now = GroupTypes.of(l);
                            if (now != before(l)) {
                                differing.add(l.toString());
                                assertEquals(COVEN, before(l), l.toString());
                                assertTrue(now == PACK || now == CLAN, l.toString());
                                assertFalse(l.species().witchType() || l.hunter() || l.werewolf() || l.species().hybridType(), l.toString());
                            }
                        }
                    }
                }
            }
        }
        assertFalse(differing.isEmpty());
    }

    @Test
    void aWitchHunterIsCovenAndBrotherhoodAndAPlainHunterBrotherhoodAlone() {
        assertEquals(GroupTypeSet.ofMask(4 | 8, BROTHERHOOD), GroupTypes.setOf(l(Species.WITCH, false, false, true)));
        assertEquals(GroupTypeSet.single(BROTHERHOOD), GroupTypes.setOf(l(Species.NONE, false, false, true)));
    }

    @Test
    void theOwnersTable() {
        assertEquals(GroupTypeSet.of(PACK, CLAN), GroupTypes.setOf(l(Species.HYBRID, false, false, false)));
        assertEquals(GroupTypeSet.of(PACK, CLAN), GroupTypes.setOf(l(Species.ORIGINAL_HYBRID, false, false, false)));
        assertEquals(GroupTypeSet.of(PACK, CLAN, COVEN), GroupTypes.setOf(l(Species.TRIBRID, false, false, false)));
        assertEquals(GroupTypeSet.of(COVEN, CLAN), GroupTypes.setOf(l(Species.HERETIC, false, false, false)));
        assertEquals(GroupTypeSet.of(CLAN, COVEN), GroupTypes.setOf(l(Species.SIPHONER, true, false, false)));
        assertEquals(GroupTypeSet.of(PACK, COVEN), GroupTypes.setOf(l(Species.WITCH, false, true, false)));
        assertEquals(GroupTypeSet.single(COVEN), GroupTypes.setOf(l(Species.SIPHONER, false, false, false)));
        assertEquals(GroupTypeSet.single(PACK), GroupTypes.setOf(l(Species.NONE, false, true, false)));
        assertEquals(GroupTypeSet.single(CLAN), GroupTypes.setOf(l(Species.NONE, true, false, false)));
        assertEquals(GroupTypeSet.single(CLAN), GroupTypes.setOf(l(Species.AUGUSTINE, true, false, false)));
        assertEquals(GroupTypeSet.single(COVEN), GroupTypes.setOf(l(Species.WITCH, false, false, false)));
        assertEquals(GroupTypeSet.single(BROTHERHOOD), GroupTypes.setOf(l(Species.NONE, false, false, false)));
    }

    @Test
    void aRaceWithNoKindIsAPackAndBecomesWhatItBecomes() {
        Leader none = new Leader(Species.NONE, false, false, false, false);
        assertEquals(GroupTypeSet.single(PACK), GroupTypes.setOf(none));
        assertEquals(GroupTypeSet.single(COVEN), GroupTypes.setOf(new Leader(Species.WITCH, false, false, false, false)));
        assertEquals(GroupTypeSet.single(BROTHERHOOD), GroupTypes.setOf(new Leader(Species.NONE, false, false, true, false)));
        assertEquals(GroupTypeSet.single(CLAN), GroupTypes.setOf(new Leader(Species.NONE, true, false, false, false)));
    }

    @Test
    void aVampireLikeSpeciesWithNoVampireFactIsAClanMain() {
        assertEquals(CLAN, GroupTypes.of(l(Species.ORIGINAL, false, false, false)));
    }

    @Test
    void canFoundAnyIsTheOrOfTheEnabledTypes() {
        Predicate<GroupType> all = t -> true;
        GroupTypeSet hybrid = GroupTypeSet.of(PACK, CLAN);
        Fit vampireNotAlpha = new Fit(false, true, false, false);
        assertTrue(GroupTypes.canFoundAny(hybrid, vampireNotAlpha, false, all));
        assertFalse(GroupTypes.canFoundAny(hybrid, vampireNotAlpha, false, t -> t != CLAN));
        assertFalse(GroupTypes.canFoundAny(GroupTypeSet.single(PACK), vampireNotAlpha, false, all));
        assertTrue(GroupTypes.canFoundAny(GroupTypeSet.single(PACK), new Fit(true, false, false, false), false, all));
        assertTrue(GroupTypes.canFoundAny(GroupTypeSet.single(BROTHERHOOD), vampireNotAlpha, true, t -> false));
    }
}

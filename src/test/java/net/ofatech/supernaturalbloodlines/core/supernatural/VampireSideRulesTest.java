package net.ofatech.supernaturalbloodlines.core.supernatural;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** R520-R523: a hybrid type uses Vampirism's own vampire skill tree on its VampirePlayer handler. */
class VampireSideRulesTest {
    private static final List<SupernaturalRace> HYBRIDS = List.of(SupernaturalRace.HYBRID, SupernaturalRace.ORIGINAL_HYBRID, SupernaturalRace.TRIBRID);
    private static final List<SupernaturalRace> OTHERS = List.of(SupernaturalRace.HUMAN, SupernaturalRace.WEREWOLF, SupernaturalRace.VAMPIRE, SupernaturalRace.ORIGINAL,
            SupernaturalRace.HERETIC, SupernaturalRace.AUGUSTINE, SupernaturalRace.HUNTER, SupernaturalRace.WITCH, SupernaturalRace.SIPHONER);

    @Test
    void theThreeHybridTypesOutsideTheVampireFactionAreEligible() {
        for (SupernaturalRace r : HYBRIDS) {
            assertTrue(VampireSideRules.eligible(r, false), r.id());
        }
    }

    @Test
    void nobodyElseIsEligibleAndAHereticStaysWithVampirismsOwnScreen() {
        for (SupernaturalRace r : OTHERS) {
            assertFalse(VampireSideRules.eligible(r, false), r.id());
        }
    }

    @Test
    void aPlayerInTheVampireFactionUsesTheRealHandlerAndIsNotEligible() {
        for (SupernaturalRace r : HYBRIDS) {
            assertFalse(VampireSideRules.eligible(r, true), r.id());
        }
    }

    @Test
    void theHookClaimsOnlyAVampireSkillSentOutsideTheVampireFaction() {
        assertTrue(VampireSideRules.claims(true, false));
        assertFalse(VampireSideRules.claims(true, true), "a vampire's own click is Vampirism's");
        assertFalse(VampireSideRules.claims(false, false), "a werewolf skill is Vampirism's");
        assertFalse(VampireSideRules.claims(false, true));
    }

    @Test
    void thePoolIsAShareOfTheIncomeRoundedDown() {
        assertEquals(5, VampireSideRules.points(10, 0.5));
        assertEquals(10, VampireSideRules.points(10, VampireSideRules.SHARE), "the shipped share");
        assertEquals(3, VampireSideRules.points(7, 0.5));
        assertEquals(0, VampireSideRules.points(1, 0.5));
        assertEquals(13, VampireSideRules.points(13, 1.0));
    }

    @Test
    void theShareNeverExceedsTheIncomeOrGoesBelowZero() {
        assertEquals(13, VampireSideRules.points(13, 7.0));
        assertEquals(0, VampireSideRules.points(13, -1.0));
        assertEquals(0, VampireSideRules.points(13, Double.NaN));
        assertEquals(0, VampireSideRules.points(-4, 0.5));
    }

    @Test
    void theVampireSideIsTakenBackOnlyFromAPlayerWhoHasNoRightToIt() {
        assertTrue(VampireSideRules.shouldClear(false, false, true));
        assertFalse(VampireSideRules.shouldClear(true, false, true), "an eligible hybrid keeps it");
        assertFalse(VampireSideRules.shouldClear(false, true, true), "a real vampire's handler is not ours");
        assertFalse(VampireSideRules.shouldClear(false, false, false), "nothing to take back");
    }

    @Test
    void theTreeIsVampirismsVampireLevelTreeAndNotTheLordTree() {
        assertEquals("vampirism:vampire/level", VampireSideRules.TREE);
    }
}

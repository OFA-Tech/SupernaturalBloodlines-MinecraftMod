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
    void theUsableVampireActionsAreTheOnesThatNeedNoVampireLevelOrBlood() {
        for (String id : List.of("regen", "vampire_rage", "vampire_invisibility", "hissing", "freeze", "dark_blood_projectile", "teleport")) {
            assertTrue(VampireSideRules.actionUsable("vampirism:" + id), id);
        }
    }

    @Test
    void everyVampireActionIsEitherUsableOrExcludedWithAReasonAndNothingIsBoth() {
        List<String> all = List.of("bat", "dark_blood_projectile", "disguise_vampire", "freeze", "half_invulnerable", "regen", "sunscreen", "summon_bat", "teleport",
                "vampire_invisibility", "vampire_rage", "hissing", "infect", "jump_boost");
        for (String path : all) {
            String id = "vampirism:" + path;
            assertTrue(VampireSideRules.actionUsable(id) ^ VampireSideRules.exclusionReason(id) != null, id + " must be usable or excluded, not both or neither");
        }
    }

    @Test
    void sunBloodAndFactionActionsAreExcludedAndOtherModsActionsAreNotThisRulesBusiness() {
        for (String id : List.of("sunscreen", "half_invulnerable", "bat", "summon_bat", "disguise_vampire", "jump_boost", "infect")) {
            assertFalse(VampireSideRules.actionUsable("vampirism:" + id), id);
        }
        assertFalse(VampireSideRules.actionUsable("werewolves:leap"));
        assertFalse(VampireSideRules.actionUsable("vampirism:no_such_action"));
    }

    @Test
    void theTreeIsVampirismsVampireLevelTreeAndNotTheLordTree() {
        assertEquals("vampirism:vampire/level", VampireSideRules.TREE);
    }

    @Test
    void theSideLevelIsTheAltarRitualsPlusHalfTheTasksUpToFourteen() {
        assertEquals(0, VampireSideRules.level(0, 0));
        assertEquals(0, VampireSideRules.level(0, 1), "one task is half a level");
        assertEquals(1, VampireSideRules.level(0, 2));
        assertEquals(3, VampireSideRules.level(2, 3));
        assertEquals(6, VampireSideRules.level(0, 13), "all thirteen vampire tasks a hybrid can take give 6 levels");
        assertEquals(14, VampireSideRules.level(8, 13), "8 rituals and every task reach the top");
        assertEquals(14, VampireSideRules.level(14, 0), "the altar alone reaches it too");
        assertEquals(14, VampireSideRules.level(99, 99), "never above the top");
        assertEquals(0, VampireSideRules.level(-3, -5), "a bad saved value is zero");
    }

    @Test
    void theAltarAsksVampirismsBloodAndStopsAtTheTop() {
        assertEquals(4000, VampireSideRules.altarBloodMb(0), "the first ritual asks as Vampirism's level 2 does");
        assertEquals(4000, VampireSideRules.altarBloodMb(1));
        assertEquals(7000, VampireSideRules.altarBloodMb(2));
        assertEquals(10000, VampireSideRules.altarBloodMb(3));
        assertEquals(10000, VampireSideRules.altarBloodMb(13));
        assertTrue(VampireSideRules.altarCanRaise(0));
        assertTrue(VampireSideRules.altarCanRaise(13));
        assertFalse(VampireSideRules.altarCanRaise(14));
        assertFalse(VampireSideRules.altarCanRaise(-1));
    }
}

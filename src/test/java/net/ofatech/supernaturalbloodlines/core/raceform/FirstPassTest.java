package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FirstPassTest {
    @Test
    void aMarkedFirstPersonRenderOfTheCameraPlayerIsAForcedPass() {
        assertTrue(FirstPass.forcedIntoView(true, true, true));
    }

    @Test
    void thirdPersonInventoryAndOtherPlayersAreNotForcedPasses() {
        assertFalse(FirstPass.forcedIntoView(true, false, true));
        assertFalse(FirstPass.forcedIntoView(true, false, false));
        assertFalse(FirstPass.forcedIntoView(true, true, false));
        assertFalse(FirstPass.forcedIntoView(false, true, true));
    }

    @Test
    void betterCombatFirstPersonModelIsOffOnlyWhileACreatureFormAndRestoredOnlyByUs() {
        assertEquals(FirstPass.Step.DISABLE, FirstPass.betterCombatStep(true, false));
        assertEquals(FirstPass.Step.NONE, FirstPass.betterCombatStep(true, true));
        assertEquals(FirstPass.Step.RESTORE, FirstPass.betterCombatStep(false, true));
        assertEquals(FirstPass.Step.NONE, FirstPass.betterCombatStep(false, false));
    }

    @Test
    void theFirstPersonArmDoesNotStartTheCreaturesAttackClip() {
        assertFalse(FirstPass.attackClipPlays(true));
        assertTrue(FirstPass.attackClipPlays(false));
    }

    @Test
    void aBetterCombatWeaponAttackInTheFirstPersonStartsTheVanillaSwingBecauseBetterCombatCancelsVanillasOwn() {
        assertEquals(FirstPass.Attack.VANILLA_SWING, FirstPass.betterCombatAttack(true, true));
    }

    @Test
    void aBetterCombatAttackSeenFromOutsideStartsTheCreaturesClipAndAHumanKeepsBetterCombatsOwn() {
        assertEquals(FirstPass.Attack.CLIP, FirstPass.betterCombatAttack(true, false));
        assertEquals(FirstPass.Attack.NONE, FirstPass.betterCombatAttack(false, true));
        assertEquals(FirstPass.Attack.NONE, FirstPass.betterCombatAttack(false, false));
    }
}

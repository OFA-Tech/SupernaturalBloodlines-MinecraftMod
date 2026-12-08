package net.ofatech.supernaturalbloodlines.core.witch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import org.junit.jupiter.api.Test;

/** R878: two witches who link pool their mana for a minute, the caster's pool first, and both cast 10% harder. Pure. */
class WitchLinkTest {
    @Test
    void aCastIsPaidFromTheCastersPoolFirstAndThePartnerPaysTheRest() {
        WitchLink.Pools small = WitchLink.take(20, 50, 12);
        assertEquals(8, small.caster(), 1e-9);
        assertEquals(50, small.partner(), 1e-9, "the partner pays nothing while the caster can");
        WitchLink.Pools big = WitchLink.take(20, 50, 30);
        assertEquals(0, big.caster(), 1e-9);
        assertEquals(40, big.partner(), 1e-9);
        WitchLink.Pools exact = WitchLink.take(20, 50, 70);
        assertEquals(0, exact.caster(), 1e-9);
        assertEquals(0, exact.partner(), 1e-9);
    }

    @Test
    void aCastThatTheTwoPoolsTogetherCannotPayTakesNothing() {
        assertNull(WitchLink.take(20, 50, 70.0001));
        assertNull(WitchLink.take(0, 0, 1));
        assertTrue(WitchLink.has(20, 50, 70));
        assertFalse(WitchLink.has(20, 50, 71));
    }

    @Test
    void aFreeCastTakesNothingFromEitherAndNeitherPoolGoesBelowZero() {
        WitchLink.Pools free = WitchLink.take(5, 7, 0);
        assertEquals(5, free.caster(), 1e-9);
        assertEquals(7, free.partner(), 1e-9);
        WitchLink.Pools negative = WitchLink.take(5, 7, -3);
        assertEquals(5, negative.caster(), 1e-9, "a negative cost is no gift");
        assertEquals(7, negative.partner(), 1e-9);
        WitchLink.Pools spent = WitchLink.take(0, 3, 3);
        assertEquals(0, spent.caster(), 1e-9);
        assertEquals(0, spent.partner(), 1e-9);
    }

    @Test
    void bothCastTenPercentHarderWhileLinkedAndNotOtherwise() {
        assertEquals(1.10, WitchLink.power(true), 1e-9);
        assertEquals(1.0, WitchLink.power(false), 1e-9);
    }

    @Test
    void aLinkStartsOnlyOnAWillingWitchWithinEightBlocksAndNeverOnOneself() {
        assertTrue(WitchLink.canStart(8.0, true, true, false));
        assertFalse(WitchLink.canStart(8.01, true, true, false), "too far");
        assertFalse(WitchLink.canStart(3.0, false, true, false), "a witch who does not sneak has not agreed");
        assertFalse(WitchLink.canStart(3.0, true, false, false), "a target who is not a witch kind");
        assertFalse(WitchLink.canStart(0.0, true, true, true), "oneself");
        assertFalse(WitchLink.canStart(-1.0, true, true, false), "no such distance");
        assertFalse(WitchLink.canStart(Double.NaN, true, true, false));
    }

    @Test
    void aLinkHoldsToSixteenBlocksWhileBothLiveAndTheMinuteIsNotOver() {
        assertTrue(WitchLink.holds(16.0, 1, true, true));
        assertFalse(WitchLink.holds(16.01, 100, true, true), "past 16 blocks");
        assertFalse(WitchLink.holds(2.0, 0, true, true), "the minute is over");
        assertFalse(WitchLink.holds(2.0, 100, false, true), "the caster died");
        assertFalse(WitchLink.holds(2.0, 100, true, false), "the partner died");
        assertFalse(WitchLink.holds(Double.NaN, 100, true, true), "another dimension is no distance");
        assertEquals(1200, WitchLink.DURATION_TICKS);
        assertEquals(6000, WitchLink.COOLDOWN_TICKS);
    }

    @Test
    void manaMathOfAFamilyATraitAndALinkTogether() {
        MagicGenes mikaelsonFirstBorn = MagicGenes.NONE.withLine(Genes.FAMILY_MIKAELSON, Set.of(Genes.TRAIT_FIRST_BORN, Genes.TRAIT_POTENT_MAGIC));
        double casterMax = WitchLine.manaMax(100, 1, mikaelsonFirstBorn, true);
        double partnerMax = WitchLine.manaMax(100, 0, MagicGenes.NONE, true);
        assertEquals(125 * 1.25 * 1.5, casterMax, 1e-9);
        assertEquals(100, partnerMax, 1e-9);
        double cost = 20 * WitchLine.spellCost(mikaelsonFirstBorn, true, "incendia");
        assertEquals(17, cost, 1e-9);
        WitchLink.Pools after = WitchLink.take(10, partnerMax, cost);
        assertEquals(0, after.caster(), 1e-9, "the caster's last 10 go first");
        assertEquals(100 - 7, after.partner(), 1e-9, "and the partner pays the 7 that are left");
        double power = WitchTier.power(1) * WitchLine.spellPower(mikaelsonFirstBorn, true, "incendia") * WitchLink.power(true);
        assertEquals(1.25 * 1.15 * 1.15 * 1.10, power, 1e-9);
    }
}

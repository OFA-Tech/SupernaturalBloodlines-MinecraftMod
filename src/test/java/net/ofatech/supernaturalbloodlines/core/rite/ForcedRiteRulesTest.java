package net.ofatech.supernaturalbloodlines.core.rite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ForcedRiteRulesTest {
    @Test
    void theSevenRitesThatAskConsentCanBeForcedAndNoOtherCan() {
        for (String rite : List.of("original_blood", "hybrid_blood", "rite_of_lineage_awaken", "rite_of_kindred_magic", "rite_of_the_drained_vessel",
                "rite_of_the_moonblood", "rite_of_the_old_blood")) {
            assertTrue(ForcedRiteRules.forcible(rite), rite);
        }
        for (String rite : List.of("immortality", "cleansing_blood", "silver_moon", "rite_of_the_five", "rite_of_lineage_reveal", "rite_of_revelation", "augustine")) {
            assertFalse(ForcedRiteRules.forcible(rite), rite + " asks no consent, or is not on the list");
        }
        assertTrue(ForcedRiteRules.bloodRite("original_blood") && ForcedRiteRules.bloodRite("hybrid_blood"));
        assertFalse(ForcedRiteRules.bloodRite("rite_of_the_old_blood"), "a gene rite is for players only");
    }

    @Test
    void onlyOneWhoCannotResistIsHelpless() {
        assertFalse(ForcedRiteRules.helpless(false, false, false, 1.0, 0.30), "a healthy one");
        assertFalse(ForcedRiteRules.helpless(false, false, false, 0.31, 0.30), "just above the limit");
        assertTrue(ForcedRiteRules.helpless(false, false, false, 0.30, 0.30), "at the limit, as force-feeding");
        assertTrue(ForcedRiteRules.helpless(true, false, false, 1.0, 0.30), "down");
        assertTrue(ForcedRiteRules.helpless(false, true, false, 1.0, 0.30), "desiccated");
        assertTrue(ForcedRiteRules.helpless(false, false, true, 1.0, 0.30), "inside a closed ring");
    }

    @Test
    void aWillingOrSelfTargetIsNeverForcedAndTheSwitchDecides() {
        assertTrue(ForcedRiteRules.mayForce(true, false, false, true));
        assertFalse(ForcedRiteRules.mayForce(false, false, false, true), "the switch is off");
        assertFalse(ForcedRiteRules.mayForce(true, true, false, true), "the caster is the target: nothing to force");
        assertFalse(ForcedRiteRules.mayForce(true, false, true, true), "sneaking is the willing way");
        assertFalse(ForcedRiteRules.mayForce(true, false, false, false), "can still resist");
    }

    @Test
    void aForcedRiteCostsTheMultiplierRoundedUp() {
        assertEquals(13_500, ForcedRiteRules.cost(9_000, 1.5));
        assertEquals(22_500, ForcedRiteRules.cost(15_000, 1.5));
        assertEquals(8, ForcedRiteRules.cost(5, 1.5), "7.5 rounded up");
        assertEquals(9_000, ForcedRiteRules.cost(9_000, 1.0));
        assertEquals(0, ForcedRiteRules.cost(0, 1.5));
    }
}

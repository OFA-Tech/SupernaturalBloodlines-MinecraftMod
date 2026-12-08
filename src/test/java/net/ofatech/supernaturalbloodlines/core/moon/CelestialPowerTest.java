package net.ofatech.supernaturalbloodlines.core.moon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

/** R877: a night of power (our eclipse, an Enhanced Celestials blood, blue or harvest moon, or our own full moon) makes the big rites cheaper and witch mana refill faster. Pure. */
class CelestialPowerTest {
    private static final int NIGHT = 13000;
    private static final int DAY = 1000;
    private static final LunarMood BLOOD = new LunarMood(LunarMood.Kind.BLOOD, false);
    private static final LunarMood BLUE = new LunarMood(LunarMood.Kind.BLUE, false);
    private static final LunarMood HARVEST = new LunarMood(LunarMood.Kind.HARVEST, false);
    private static final LunarMood ECLIPSE = new LunarMood(LunarMood.Kind.ECLIPSE, false);
    private static final LunarMood SUPER_ONLY = new LunarMood(LunarMood.Kind.NONE, true);

    @Test
    void ourFullMoonNightIsANightOfPowerWithOrWithoutEnhancedCelestials() {
        assertTrue(CelestialPower.running(false, 0, NIGHT, LunarMood.NONE, false));
        assertTrue(CelestialPower.running(false, 0, NIGHT, SUPER_ONLY, false), "a plain super moon on the full moon is still the full moon");
        assertFalse(CelestialPower.running(false, 0, DAY, LunarMood.NONE, false), "the day of the full moon is not its night");
        assertFalse(CelestialPower.running(false, 3, NIGHT, LunarMood.NONE, false), "any other phase is an ordinary night");
    }

    @Test
    void ourEclipseAndTheThreeEnhancedCelestialsEventsAreNightsOfPowerOnAnyPhase() {
        assertTrue(CelestialPower.running(false, 3, NIGHT, LunarMood.NONE, true), "our eclipse");
        for (LunarMood mood : new LunarMood[] {BLOOD, BLUE, HARVEST, ECLIPSE}) {
            assertTrue(CelestialPower.running(false, 3, NIGHT, mood, false), mood.kind() + " on a quarter moon");
        }
        assertFalse(CelestialPower.running(false, 3, NIGHT, SUPER_ONLY, false), "a super moon that is not a full moon has no event");
    }

    @Test
    void aWorldWithNoNightHasNoNightOfPower() {
        assertFalse(CelestialPower.running(true, 0, NIGHT, BLOOD, true), "the Nether and the End have fixed time");
    }

    @Test
    void theDiscountAndTheRefillFactorFollowTheEventAndStayInRange() {
        assertEquals(0.75, CelestialPower.riteFactor(true, 0.25), 1e-9);
        assertEquals(1.0, CelestialPower.riteFactor(false, 0.25), 1e-9);
        assertEquals(1.0, CelestialPower.riteFactor(true, 0.0), 1e-9);
        assertEquals(0.1, CelestialPower.riteFactor(true, 5.0), 1e-9, "a discount above 90% is cut to 90%");
        assertEquals(1.0, CelestialPower.riteFactor(true, -1.0), 1e-9, "a negative discount is no surcharge");
        assertEquals(2.0, CelestialPower.manaFactor(true, 2.0), 1e-9);
        assertEquals(1.0, CelestialPower.manaFactor(false, 2.0), 1e-9);
        assertEquals(1.0, CelestialPower.manaFactor(true, 0.3), 1e-9, "a slowdown is not a boost");
    }

    @Test
    void theBigRitesAreTheEightTheOwnerNamed() {
        assertEquals(Set.of("supernaturalbloodlines:immortality", "supernaturalbloodlines:rite_of_lineage_reveal", "supernaturalbloodlines:rite_of_lineage_awaken",
                "supernaturalbloodlines:rite_of_the_old_blood", "supernaturalbloodlines:rite_of_the_moon", "supernaturalbloodlines:hybrid_blood",
                "supernaturalbloodlines:rite_of_the_phoenix_sword", "supernaturalbloodlines:rite_of_eight_lives"), CelestialPower.BIG_RITES);
        assertTrue(CelestialPower.isBig("supernaturalbloodlines:immortality"));
        assertFalse(CelestialPower.isBig("supernaturalbloodlines:rite_of_the_ward"));
        assertFalse(CelestialPower.isBig(null));
    }
}

package net.ofatech.supernaturalbloodlines.core.sun;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** R702: the sun burns only where a real sky has a sun that rises and sets. */
class SunRuleTest {
    @Test
    void anOrdinaryDayUnderASkyBurns() {
        assertTrue(SunRule.up(true, true, false, false));
    }

    @Test
    void nightDoesNotBurn() {
        assertFalse(SunRule.up(false, true, false, false));
    }

    @Test
    void noSkyLightNeverBurns() {
        assertFalse(SunRule.up(true, false, false, false));
        assertFalse(SunRule.up(true, false, false, true));
    }

    @Test
    void aDimensionOnTheNoSunListNeverBurnsEvenAtNoon() {
        assertFalse(SunRule.up(true, true, true, false));
    }

    @Test
    void theSunAlwaysListBurnsWithoutADayCycle() {
        assertTrue(SunRule.up(false, true, false, true));
    }

    @Test
    void whenBothListsNameTheDimensionTheSafeOneWins() {
        assertFalse(SunRule.up(true, true, true, true));
    }
}

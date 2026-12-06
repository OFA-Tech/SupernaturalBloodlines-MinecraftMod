package net.ofatech.supernaturalbloodlines.core.wheel;

import static net.ofatech.supernaturalbloodlines.core.wheel.WheelChoice.INFINITY;
import static net.ofatech.supernaturalbloodlines.core.wheel.WheelChoice.OURS_ONLY;
import static net.ofatech.supernaturalbloodlines.core.wheel.WheelChoice.OURS_WITH_STONES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WheelChoiceTest {
    @Test
    void anOldFalseBecomesOursOnlyAndAnOldTrueKeepsTheDefault() {
        assertEquals(OURS_ONLY, WheelChoice.migrated(false, OURS_WITH_STONES));
        assertEquals(OURS_WITH_STONES, WheelChoice.migrated(true, OURS_WITH_STONES));
    }

    @Test
    void aChoiceTheSettingAlreadyHoldsIsNeverOverwritten() {
        assertEquals(INFINITY, WheelChoice.migrated(false, INFINITY));
        assertEquals(INFINITY, WheelChoice.migrated(true, INFINITY));
        assertEquals(OURS_ONLY, WheelChoice.migrated(true, OURS_ONLY));
    }

    @Test
    void onlyTheInfinityChoiceWithTheModAndAUsableScreenOpensHisWheel() {
        assertTrue(WheelChoice.opensInfinity(INFINITY, true, true));
        assertFalse(WheelChoice.opensInfinity(INFINITY, false, true), "his mod was removed: our wheel");
        assertFalse(WheelChoice.opensInfinity(INFINITY, true, false), "his classes changed: our wheel");
        assertFalse(WheelChoice.opensInfinity(OURS_WITH_STONES, true, true));
        assertFalse(WheelChoice.opensInfinity(OURS_ONLY, true, true));
    }

    @Test
    void theInfinityCategoryIsOnOurWheelOnlyForTheDefaultChoiceAndAPlayerWhoCarriesSomething() {
        assertTrue(WheelChoice.stoneCategoryShown(OURS_WITH_STONES, true));
        assertFalse(WheelChoice.stoneCategoryShown(OURS_WITH_STONES, false), "nothing carried: no Infinity category");
        assertFalse(WheelChoice.stoneCategoryShown(OURS_ONLY, true), "the player chose a wheel without the stones");
        assertFalse(WheelChoice.stoneCategoryShown(INFINITY, true), "his wheel opens on the key: ours has no category for it");
    }

    @Test
    void theStonesAreOnOurWheelOnlyForTheDefaultChoice() {
        assertTrue(OURS_WITH_STONES.stonesOnOurWheel());
        assertFalse(OURS_ONLY.stonesOnOurWheel());
        assertFalse(INFINITY.stonesOnOurWheel());
    }
}

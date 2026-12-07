package net.ofatech.supernaturalbloodlines.core.blood;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HybridHungerTest {
    @Test
    void foodMatchingTheMirrorChangesNothing() {
        assertEquals(12, HybridHunger.blood(12, 12, 12));
    }

    @Test
    void vanillaDrainingFoodDrainsTheBlood() {
        assertEquals(11, HybridHunger.blood(12, 12, 11));
        assertEquals(0, HybridHunger.blood(1, 1, 0));
    }

    @Test
    void eatenFoodAddsNoBlood() {
        assertEquals(12, HybridHunger.blood(12, 12, 15));
        assertEquals(12, HybridHunger.blood(12, 12, 20));
    }

    @Test
    void aBloodChangeFromOutsideWinsOverTheFood() {
        assertEquals(17, HybridHunger.blood(12, 17, 12));
        assertEquals(3, HybridHunger.blood(12, 3, 12));
    }

    @Test
    void aFirstTickKeepsTheSavedBloodWhateverTheFoodIs() {
        assertEquals(12, HybridHunger.blood(HybridHunger.UNKNOWN, 12, 5));
        assertEquals(12, HybridHunger.blood(HybridHunger.UNKNOWN, 12, 20));
        assertEquals(0, HybridHunger.blood(HybridHunger.UNKNOWN, 0, 20));
    }

    @Test
    void theBloodStaysInRange() {
        assertEquals(0, HybridHunger.blood(0, 0, -3));
        assertEquals(20, HybridHunger.blood(20, 20, 20));
    }
}

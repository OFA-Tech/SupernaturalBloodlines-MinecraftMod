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

    /** R704, I17: the food owners of the pack all reach the bar through FoodData, so one rule answers for them (the table is in docs/compat/modpack-wave2-food-world.md). */
    @Test
    void aSourceThatLowersTheBarSpendsBlood() {
        // Artifacts' ender pearl hunger cost sets the food level lower; a Hunger effect or any exhaustion does the same
        assertEquals(10, HybridHunger.blood(12, 12, 10));
    }

    @Test
    void aSourceThatRaisesTheBarEveryTickIsWastedEveryTick() {
        // a Saturation effect, Alex's Caves candy or Cataclysm food: the mirror writes the blood back, so the next tick starts from it again
        int blood = 12;
        int mirrored = 12;
        for (int tick = 0; tick < 5; tick++) {
            int food = Math.min(20, mirrored + 4);
            blood = HybridHunger.blood(mirrored, blood, food);
            mirrored = blood;
        }
        assertEquals(12, blood);
    }

    @Test
    void aBottleInTheSameTickAsFoodKeepsOnlyTheBottle() {
        // the bottle moved the thirst to 17 (not through the mirror) while some food also raised the bar to 20
        assertEquals(17, HybridHunger.blood(12, 17, 20));
    }

    @Test
    void eatenFoodDoesNotRaiseBloodSaturation() {
        assertEquals(2f, HybridHunger.saturation(2f, 7.5f, 12));
    }

    @Test
    void exhaustionSpendsSaturationAndThatIsKept() {
        assertEquals(1f, HybridHunger.saturation(2f, 1f, 12));
    }

    @Test
    void aFirstTickKeepsTheSavedSaturationButNeverAboveTheBlood() {
        assertEquals(3f, HybridHunger.saturation(HybridHunger.UNKNOWN, 3f, 12));
        assertEquals(5f, HybridHunger.saturation(HybridHunger.UNKNOWN, 9f, 5));
        assertEquals(4f, HybridHunger.saturation(6f, 6f, 4), "saturation never exceeds the blood, as vanilla caps it at the food level");
    }

    @Test
    void humanBloodGivesMoreSaturationThanAnimal() {
        assertEquals(6f, HybridHunger.fed(0f, 5, true, 20));
        assertEquals(1.5f, HybridHunger.fed(0f, 5, false, 20));
        assertEquals(20f, HybridHunger.fed(18f, 5, true, 20), "capped at the blood after feeding");
    }

    @Test
    void theBloodStaysInRange() {
        assertEquals(0, HybridHunger.blood(0, 0, -3));
        assertEquals(20, HybridHunger.blood(20, 20, 20));
    }
}

package net.ofatech.supernaturalbloodlines.compat.horizons;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

class HorizonsHudTest {
    @Test
    void withoutHorizonsTheFoodSpotIsTensuras() {
        assertTrue(HorizonsHud.foodSpotFree(false, null));
    }

    @Test
    void aHungerPanelHorizonsMovedIsNotTheSpotWeDrawAt() {
        assertFalse(HorizonsHud.foodSpotFree(true, true));
    }

    @Test
    void aHungerPanelLeftAloneIsFree() {
        assertTrue(HorizonsHud.foodSpotFree(true, false));
    }

    @Test
    void anAnswerWeCannotReadKeepsTheOriginals() {
        assertFalse(HorizonsHud.foodSpotFree(true, null));
    }

    @Test
    void theBloodSpotAsksBeforeItHidesTensurasFood() {
        assertTrue(SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/hud/client/tensura/BloodInFoodSpot.java").contains("HorizonsHud.foodSpotFree()"));
    }
}

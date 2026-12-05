package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HumanBonusTest {
    @Test
    void humanFormScalesThePositivePart() {
        assertEquals(0.45, HumanBonus.scale(0.50, true, 0.10), 1e-9);
    }

    @Test
    void trueFormIsUntouched() {
        assertEquals(0.50, HumanBonus.scale(0.50, false, 0.10), 1e-9);
    }

    @Test
    void negativeModifiersAreUntouched() {
        assertEquals(-0.50, HumanBonus.scale(-0.50, true, 0.10), 1e-9);
    }

    @Test
    void zeroStaysZero() {
        assertEquals(0, HumanBonus.scale(0, true, 0.10), 1e-9);
    }

    @Test
    void penaltyIsClampedToZeroAndOne() {
        assertEquals(0.5, HumanBonus.scale(0.5, true, -1), 1e-9);
        assertEquals(0, HumanBonus.scale(0.5, true, 5), 1e-9);
    }
}

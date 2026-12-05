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
    void offsetsAreTheNegativePenaltyOfTheSummedPositiveAmounts() {
        var offsets = HumanBonus.offsets(java.util.List.of(
                new HumanBonus.Template("a", 0, 10), new HumanBonus.Template("a", 0, 5), new HumanBonus.Template("a", 1, 0.5), new HumanBonus.Template("b", 0, -4)), 0.10);
        assertEquals(2, offsets.size());
        assertEquals(-1.5, offsets.get(new HumanBonus.Key("a", 0)), 1e-9);
        assertEquals(-0.05, offsets.get(new HumanBonus.Key("a", 1)), 1e-9);
    }

    @Test
    void aDrawbackOrAZeroPenaltyGivesNoOffset() {
        assertEquals(java.util.Map.of(), HumanBonus.offsets(java.util.List.of(new HumanBonus.Template("a", 0, -4)), 0.10));
        assertEquals(java.util.Map.of(), HumanBonus.offsets(java.util.List.of(new HumanBonus.Template("a", 0, 4)), 0));
    }

    @Test
    void penaltyIsClampedToZeroAndOne() {
        assertEquals(0.5, HumanBonus.scale(0.5, true, -1), 1e-9);
        assertEquals(0, HumanBonus.scale(0.5, true, 5), 1e-9);
    }
}

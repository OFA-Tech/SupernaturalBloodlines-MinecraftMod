package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

class CrouchOffsetTest {
    @Test
    void theCrouchDropOfThePlayerRendererIsGivenBack() {
        assertArrayEquals(new double[] {0.0, 0.125, 0.0}, CrouchOffset.undo(0.0, -0.125, 0.0));
        assertArrayEquals(new double[] {0.0, 0.25, 0.0}, CrouchOffset.undo(0.0, -0.25, 0.0), "a scaled player drops further and gets it all back");
    }

    @Test
    void aStandingPlayerHasNothingToUndo() {
        assertArrayEquals(new double[] {0.0, 0.0, 0.0}, CrouchOffset.undo(0.0, 0.0, 0.0));
    }
}

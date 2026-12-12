package net.ofatech.supernaturalbloodlines.shared.hub.kit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RaceLabelTest {
    @Test
    void theSameNameIsOne() {
        assertTrue(RaceLabel.same("Vampire", "Vampire"));
        assertTrue(RaceLabel.same("Vampire", "vampire"));
        assertTrue(RaceLabel.same(" Vampire", "VAMPIRE "));
    }

    @Test
    void differentNamesStayTwo() {
        assertFalse(RaceLabel.same("Vampire", "Elf"));
        assertFalse(RaceLabel.same("Vampire", "Vampire Lord"));
        assertFalse(RaceLabel.same("Vampire", ""));
        assertFalse(RaceLabel.same(null, "Vampire"));
    }
}

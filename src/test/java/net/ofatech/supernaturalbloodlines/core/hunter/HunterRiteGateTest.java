package net.ofatech.supernaturalbloodlines.core.hunter;

import static net.ofatech.supernaturalbloodlines.core.hunter.PhoenixRules.ALREADY;
import static net.ofatech.supernaturalbloodlines.core.hunter.PhoenixRules.FORGE;
import static net.ofatech.supernaturalbloodlines.core.hunter.PhoenixRules.LIVES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class HunterRiteGateTest {
    @Test
    void theSwordIsForgedByAnyHunterAndNobodyElse() {
        assertNull(PhoenixRules.gate(FORGE, true, 1, 0, true));
        assertEquals(PhoenixRules.NOT_HUNTER, PhoenixRules.gate(FORGE, false, 0, 0, true));
        assertEquals(PhoenixRules.SWITCHED_OFF, PhoenixRules.gate(FORGE, true, 9, 0, false));
    }

    @Test
    void eightLivesNeedALevelFiveHunterWithNoLives() {
        assertEquals(PhoenixRules.TOO_LOW, PhoenixRules.gate(LIVES, true, 4, 0, true));
        assertNull(PhoenixRules.gate(LIVES, true, 5, 0, true));
        assertEquals(PhoenixRules.NOT_HUNTER, PhoenixRules.gate(LIVES, false, 14, 0, true));
        assertEquals(ALREADY, PhoenixRules.gate(LIVES, true, 14, 3, true), "one set of lives per player");
        assertEquals(PhoenixRules.SWITCHED_OFF, PhoenixRules.gate(LIVES, true, 14, 0, false));
    }
}

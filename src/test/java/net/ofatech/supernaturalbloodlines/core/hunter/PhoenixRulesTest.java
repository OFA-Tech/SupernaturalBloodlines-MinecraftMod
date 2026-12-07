package net.ofatech.supernaturalbloodlines.core.hunter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PhoenixRulesTest {
    @Test
    void onlyAVampireBloodedNonOriginalIsTrapped() {
        assertTrue(PhoenixRules.trappable(true, false));
        assertFalse(PhoenixRules.trappable(true, true), "an Original is never trapped");
        assertFalse(PhoenixRules.trappable(false, false), "a human is not trapped");
    }

    @Test
    void aBlowIsLethalWhenNothingIsLeft() {
        assertTrue(PhoenixRules.lethal(0f));
        assertTrue(PhoenixRules.lethal(-2f));
        assertFalse(PhoenixRules.lethal(0.5f));
    }

    @Test
    void theFinalDamageIsSeventyPercentAndNeverKills() {
        assertEquals(14f, PhoenixRules.finalDamage(20f, 20f), 1e-6);
        assertEquals(4f, PhoenixRules.finalDamage(5f, 20f), 1e-6, "capped at health minus one");
        assertEquals(0f, PhoenixRules.finalDamage(1f, 20f), 1e-6);
        assertEquals(0f, PhoenixRules.finalDamage(0f, 20f), 1e-6);
    }

    @Test
    void hidingAndTimedStatesEndAtTheirTime() {
        assertTrue(PhoenixRules.hidden(100, 99));
        assertFalse(PhoenixRules.hidden(100, 100));
        assertEquals(50, PhoenixRules.ticksLeft(150, 100));
        assertEquals(0, PhoenixRules.ticksLeft(100, 150));
        assertTrue(PhoenixRules.active(1000, 999));
        assertFalse(PhoenixRules.active(1000, 1000));
    }

    @Test
    void theNumbersAreTheSpecs() {
        assertEquals(12000, PhoenixRules.HIDE_TICKS);
        assertEquals(12000, PhoenixRules.HAUNT_TICKS);
        assertEquals(12000, PhoenixRules.TRAP_WINDOW_TICKS);
        assertEquals(24000, PhoenixRules.CURSE_TICKS);
        assertEquals(48.0, PhoenixRules.SENSE_RANGE, 1e-9);
        assertEquals(128.0, PhoenixRules.SWORD_SENSE_RANGE, 1e-9);
        assertEquals(5, PhoenixRules.EIGHT_LIVES_MIN_LEVEL);
    }
}

package net.ofatech.supernaturalbloodlines.core.appearance;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RaceChangeTest {
    @Test
    void anotherRaceWipes() {
        assertTrue(RaceChange.wipes("tensura:lizardman", "tensura:dragonewt"));
    }

    @Test
    void sameRaceOrFirstRaceDoesNot() {
        assertFalse(RaceChange.wipes("tensura:elf", "tensura:elf"));
        assertFalse(RaceChange.wipes(null, "tensura:human"));
        assertFalse(RaceChange.wipes("tensura:human", null));
    }
}

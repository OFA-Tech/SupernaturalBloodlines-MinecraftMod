package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ModeListTest {
    private static final List<String> PREDATOR = List.of("Predation", "Analysis", "Stomach", "Mimicry", "Isolation");

    @Test
    void aSkillWithOneModeHasNoList() {
        assertNull(ModeList.of(List.of("Default"), 0));
        assertNull(ModeList.of(List.of(), 0));
    }

    @Test
    void theCompactLineIsTheOneBasedPositionAndTheCurrentName() {
        assertEquals("1/5 Predation", ModeList.of(PREDATOR, 0).compact());
        assertEquals("4/5 Mimicry", ModeList.of(PREDATOR, 3).compact());
    }

    @Test
    void theFullLineBracketsTheCurrentModeAndKeepsTheOrder() {
        assertEquals("Predation \u00b7 [Analysis] \u00b7 Stomach \u00b7 Mimicry \u00b7 Isolation", ModeList.of(PREDATOR, 1).full());
        assertEquals("[Predation] \u00b7 Analysis \u00b7 Stomach \u00b7 Mimicry \u00b7 Isolation", ModeList.of(PREDATOR, 0).full());
    }

    @Test
    void aModeOutsideTheListIsClampedNotTrusted() {
        assertEquals(4, ModeList.of(PREDATOR, 9).current());
        assertEquals(0, ModeList.of(PREDATOR, -3).current());
        assertEquals("Isolation", ModeList.of(PREDATOR, 9).currentName());
    }

    @Test
    void theListIsACopy() {
        List<String> names = new java.util.ArrayList<>(PREDATOR);
        ModeList list = ModeList.of(names, 0);
        names.set(0, "changed");
        assertEquals("Predation", list.currentName());
        assertEquals(5, list.count());
    }

    @Test
    void theViewKeepsItsModesThroughTheCopies() {
        ModeList list = ModeList.of(PREDATOR, 2);
        SlotView v = new SlotView(net.minecraft.resources.ResourceLocation.parse("a:b"), "R", 0f, 0, false, null, "Predator", "Stomach").withModes(list);
        assertEquals(list, v.modes());
        assertEquals(list, v.withKey("F").modes());
        assertEquals(list, v.withDescription("d").modes());
        assertEquals(list, v.withMastery(null).modes());
        assertNull(SlotView.EMPTY.modes());
        assertFalse(v.isEmpty());
        assertTrue(v.modes().count() > 1);
    }
}

package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.ofatech.supernaturalbloodlines.core.raceform.ArmColour;
import org.junit.jupiter.api.Test;

/** The colour a first-person arm gets when a creature has no arm part to draw: the average of the creature's own texture. */
class ArmColourTest {
    @Test
    void averagesTheOpaquePixels() {
        int[] pixels = {0xFF204060, 0xFF406080};
        assertEquals(0x305070, ArmColour.average(pixels));
    }

    @Test
    void transparentPixelsDoNotCount() {
        int[] pixels = {0xFF00FF00, 0x00FF0000, 0x00FF0000};
        assertEquals(0x00FF00, ArmColour.average(pixels));
    }

    @Test
    void aTextureWithNothingOpaqueGivesGrey() {
        assertEquals(ArmColour.FALLBACK, ArmColour.average(new int[] {0x00123456, 0x00654321}));
        assertEquals(ArmColour.FALLBACK, ArmColour.average(new int[0]));
    }
}

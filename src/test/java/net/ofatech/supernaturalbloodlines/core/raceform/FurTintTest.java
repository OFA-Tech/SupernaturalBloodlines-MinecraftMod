package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FurTintTest {
    private static final int[] PATTERN = {0xFF202020, 0xFF606060, 0xFF909090, 0xFFE0E0E0, 0x00000000, 0x80404040};

    @Test
    void theDarkerAndLighterPixelsOfThePatternStayDarkerAndLighter() {
        for (int colour : new int[] {0x8E1B22, 0x3A6FA8, 0xD8B25A, 0x6A3FA0}) {
            int[] out = FurTint.tint(PATTERN, colour);
            for (int i = 0; i < PATTERN.length; i++) {
                for (int j = 0; j < PATTERN.length; j++) {
                    if (PATTERN[i] >>> 24 != 0 && PATTERN[j] >>> 24 != 0 && FurTint.luma(PATTERN[i]) < FurTint.luma(PATTERN[j])) {
                        assertTrue(FurTint.luma(out[i]) <= FurTint.luma(out[j]), Integer.toHexString(colour) + " pixel " + i + " vs " + j);
                    }
                }
            }
        }
    }

    @Test
    void thePatternAsAWholeTakesTheColour() {
        int[] flat = new int[16];
        java.util.Arrays.fill(flat, 0xFF808080);
        int[] out = FurTint.tint(flat, 0x3A6FA8);
        for (int px : out) {
            assertEquals(0xFF3A6FA8, px);
        }
        // a pattern with detail: the average colour is the chosen one (to the rounding)
        int[] tinted = FurTint.tint(PATTERN, 0x808080);
        long sum = 0;
        int n = 0;
        for (int px : tinted) {
            if (px >>> 24 != 0) {
                sum += px >> 8 & 0xFF;
                n++;
            }
        }
        assertTrue(Math.abs(sum / n - 0x80) <= 20, "mean " + sum / n);
    }

    @Test
    void alphaIsKeptAndClearPixelsStayClear() {
        int[] out = FurTint.tint(PATTERN, 0x3A6FA8);
        assertEquals(0, out[4]);
        assertEquals(0x80, out[5] >>> 24);
        assertEquals(0xFF, out[0] >>> 24);
    }

    @Test
    void aBlackFurStaysDarkWithItsDetail() {
        int[] out = FurTint.tint(PATTERN, 0x180C06);
        assertTrue(FurTint.luma(out[3]) > FurTint.luma(out[0]));
        assertTrue((out[3] >> 16 & 0xFF) < 0x60, "still a dark wolf");
    }

    @Test
    void aPatternWithNothingInItIsEmpty() {
        assertEquals(0, FurTint.tint(new int[8], 0xFFFFFF)[3]);
    }
}

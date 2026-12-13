package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class HairRecolourTest {
    private static final int SKIN = 0xFFC69679;
    private static final int DARK = 0xFF2A1A10;
    private static final int LIGHT = 0xFF6A4A30;

    /** A head: skin-toned face with two rows of hair on the front (hair line 1), dark and light hair on the top, the back and the hat layer, eyes on the front. */
    private static int[] head() {
        int[] px = new int[64 * 64];
        for (int y = 8; y < 16; y++) {
            for (int x = 8; x < 16; x++) {
                px[y * 64 + x] = y < 10 ? DARK : SKIN;
            }
        }
        px[12 * 64 + 8] = DARK;
        px[12 * 64 + 9] = 0xFF101010;
        px[12 * 64 + 14] = 0xFF101010;
        for (int y = 0; y < 8; y++) {
            for (int x = 8; x < 16; x++) {
                px[y * 64 + x] = (x + y) % 2 == 0 ? DARK : LIGHT;
            }
        }
        for (int y = 8; y < 16; y++) {
            for (int x = 24; x < 32; x++) {
                px[y * 64 + x] = DARK;
            }
        }
        px[9 * 64 + 40 + 1] = LIGHT;
        return px;
    }

    private static FaceMap map() {
        return new FaceMap(FaceMap.STEVE.eyes(), FaceMap.STEVE.mouth(), Optional.empty(), 1, SKIN, false, false, 0L);
    }

    @Test
    void beardAveragesOnlyTheHairIncludingTheHat() {
        int[] skin = new int[64 * 64];
        skin[8] = DARK;
        skin[9 * 64 + 41] = LIGHT;
        skin[12 * 64 + 9] = 0xFF101010;
        skin[10 * 64 + 8] = SKIN;
        assertEquals(0x4A3220, HairRecolour.average(skin, map()));
        assertEquals(Tint.NONE, HairRecolour.average(new int[64 * 64], map()));
    }

    @Test
    void hairTakesTheColourAndKeepsItsLightAndDark() {
        int[] m = HairRecolour.mask(head(), map(), 0x808080);
        int dark = m[0 * 64 + 8];
        int light = m[0 * 64 + 9];
        assertEquals(0xFF, dark >>> 24);
        assertTrue((light >> 16 & 0xFF) > (dark >> 16 & 0xFF), "the light strands stay lighter than the dark ones");
        assertEquals(dark >> 16 & 0xFF, dark >> 8 & 0xFF, "a grey colour stays grey");
        assertTrue(m[8 * 64 + 28] != 0, "the back of the head is hair");
        assertTrue(m[9 * 64 + 41] != 0, "so is the hat layer");
    }

    @Test
    void theFaceBelowTheHairLineAndItsSkinToneAreLeftAlone() {
        int[] m = HairRecolour.mask(head(), map(), 0x808080);
        assertEquals(0, m[12 * 64 + 9], "an eye");
        assertEquals(0, m[14 * 64 + 12], "the skin of the face");
        assertTrue(m[12 * 64 + 8] != 0, "a lock of hair beside the face, below the hair line");
        assertTrue(m[8 * 64 + 12] != 0 && m[9 * 64 + 12] != 0, "the fringe on the first two rows");
    }

    @Test
    void aHeadWithNoHairPaintsNothing() {
        int[] bald = new int[64 * 64];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 32; x++) {
                bald[y * 64 + x] = SKIN;
            }
        }
        for (int v : HairRecolour.mask(bald, map(), 0xFF0000)) {
            assertEquals(0, v);
        }
    }

    @Test
    void theColourIsTheChosenOneOnAverage() {
        int[] px = new int[64 * 64];
        java.util.Arrays.fill(px, 0xFF2A1A10);
        int[] m = HairRecolour.mask(px, map(), 0xD8B25A);
        assertEquals(0xFFD8B25A, m[0 * 64 + 8], "a hair of one shade becomes the colour itself");
    }
}

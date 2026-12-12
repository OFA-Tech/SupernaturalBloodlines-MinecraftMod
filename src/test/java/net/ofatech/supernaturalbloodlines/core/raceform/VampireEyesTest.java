package net.ofatech.supernaturalbloodlines.core.raceform;

import static net.ofatech.supernaturalbloodlines.core.raceform.Faces.NO_OVERLAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VampireEyesTest {
    private static final int IRIS = 0xFF3246A0;

    private static int at(int[] mask, int x, int y) {
        return mask[y * 64 + x];
    }

    private static int lit(int[] mask) {
        int n = 0;
        for (int px : mask) {
            n += px != 0 ? 1 : 0;
        }
        return n;
    }

    @Test
    void ownColourIsTheSkinsIrisPixelForPixel() {
        int[] mask = VampireEyes.paint(Faces.STEVE, NO_OVERLAY, FaceMap.of(Faces.STEVE, NO_OVERLAY), false, false);
        // Steve's eyes: the iris at x 2 and x 5 of row 4; the head front starts at x 8, y 8
        assertEquals(IRIS, at(mask, 10, 12));
        assertEquals(IRIS, at(mask, 13, 12));
        assertEquals(2, lit(mask), "only the iris, not the whites");
    }

    @Test
    void darkIsTheSameHueAtFortyFivePercent() {
        int dark = VampireEyes.darken(IRIS);
        int[] own = {0x32, 0x46, 0xA0};
        int[] got = {dark >> 16 & 0xFF, dark >> 8 & 0xFF, dark & 0xFF};
        for (int i = 0; i < 3; i++) {
            assertEquals(own[i] * 45 / 100, got[i], "channel " + i);
        }
        assertEquals(0xFF, dark >>> 24);
        // the brightest channel is 45% of the original brightest
        assertEquals(0xA0 * 45 / 100, got[2]);
    }

    @Test
    void darkKeepsTheHueOfEveryColour() {
        for (int rgb : new int[] {0xFF8C2A1E, 0xFF2EA03C, 0xFFC8C8C8, 0xFF1020F0}) {
            int d = VampireEyes.darken(rgb);
            int sr = rgb >> 16 & 0xFF;
            int sg = rgb >> 8 & 0xFF;
            int sb = rgb & 0xFF;
            int dr = d >> 16 & 0xFF;
            int dg = d >> 8 & 0xFF;
            int db = d & 0xFF;
            // the channels keep their proportions (up to the rounding of each), which is the hue and the saturation
            assertTrue(Math.abs(sr * dg - sg * dr) <= 255 && Math.abs(sg * db - sb * dg) <= 255 && Math.abs(sr * db - sb * dr) <= 255, Integer.toHexString(rgb));
            assertTrue(Math.max(dr, Math.max(dg, db)) <= Math.max(sr, Math.max(sg, sb)) * 46 / 100 + 1);
        }
    }

    @Test
    void theDarkMaskIsTheOwnMaskDarkened() {
        FaceMap map = FaceMap.of(Faces.STEVE, NO_OVERLAY);
        int[] own = VampireEyes.paint(Faces.STEVE, NO_OVERLAY, map, false, false);
        int[] dark = VampireEyes.paint(Faces.STEVE, NO_OVERLAY, map, true, false);
        for (int i = 0; i < own.length; i++) {
            assertEquals(own[i] == 0 ? 0 : VampireEyes.darken(own[i]), dark[i], "pixel " + i);
        }
    }

    @Test
    void eyesTwoRowsTallAreTwoRowsTall() {
        int[] face = Faces.of("HHHHHHHH", "HHHHHHHH", "........", "........", ".wb..bw.", ".wb..bw.", "...mm...", "........");
        int[] mask = VampireEyes.paint(face, NO_OVERLAY, FaceMap.of(face, NO_OVERLAY), false, false);
        assertEquals(4, lit(mask));
        assertEquals(IRIS, at(mask, 10, 12));
        assertEquals(IRIS, at(mask, 10, 13));
    }

    @Test
    void underTheHatTheMaskIsOnTheHatAndTakesTheHatsColour() {
        int[] hat = Faces.of("xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xkkxxkkx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx");
        FaceMap map = FaceMap.of(Faces.STEVE, hat);
        int[] mask = VampireEyes.paint(Faces.STEVE, hat, map, false, map.eyesOnOverlay());
        assertTrue(map.eyesOnOverlay());
        assertEquals(0xFF0A0A0A, at(mask, 42, 12), "the hat's own pixel is the eye colour there");
        assertEquals(0xFF0A0A0A, at(mask, 45, 12));
        assertEquals(0, at(mask, 10, 12), "and nothing on the face under it");
    }

    @Test
    void theEyeNumberIsTheStyleTimesTwoPlusTheDarkBit() {
        assertEquals(VampireEyes.OWN, VampireEyes.style(0));
        assertEquals(VampireEyes.DARK, VampireEyes.style(1));
        assertEquals(VampireEyes.OWN, VampireEyes.style(2));
        assertEquals(VampireEyes.DARK, VampireEyes.style(11));
        assertEquals(EyeStyle.SLIT, EyeStyle.of(10));
        assertEquals(EyeStyle.IRIS_WHITE, EyeStyle.of(3));
        for (int stored : new int[] {12, 13, 16, -3}) {
            assertEquals(VampireEyes.OWN, VampireEyes.style(stored), "a number Vampirism stored from before the styles reads as own colour: " + stored);
            assertEquals(EyeStyle.IRIS, EyeStyle.of(stored));
            assertEquals(0, EyeStyle.normalise(stored));
        }
        for (EyeStyle s : EyeStyle.values()) {
            for (boolean dark : new boolean[] {false, true}) {
                assertEquals(s, EyeStyle.of(s.store(dark)));
                assertEquals(dark, EyeStyle.dark(s.store(dark)));
                assertTrue(s.store(dark) <= 16, "Vampirism keeps eye numbers 0 to 16");
            }
        }
    }

    @Test
    void noSkinGivesNoEyes() {
        assertEquals(0, lit(VampireEyes.paint(null, null, FaceMap.STEVE, false, false)));
    }
}

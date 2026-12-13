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

    /**
     * Owner 2026-12-13 (round 3: "the vampire flare is too faint"): a flared vampire iris is clearly brighter and more saturated, on a picked colour as on a dark one,
     * yet a step below a werewolf's rank glow (#1821): its brightness stays under the rank colours' full brightness, and it is drawn full bright, not added on top.
     */
    @Test
    void aVampiresFlareIsClearlyBrighterYetAStepBelowTheRankGlow() {
        for (int iris : new int[] {0xFF2FA8A0, 0xFF47352B, 0xFF8B1A1A, 0xFF3A4FB0}) {
            float[] before = net.ofatech.supernaturalbloodlines.core.appearance.FurColours.toHsb(iris & 0xFFFFFF);
            float[] after = net.ofatech.supernaturalbloodlines.core.appearance.FurColours.toHsb(VampireEyes.glowColour(iris) & 0xFFFFFF);
            assertTrue(after[2] >= Math.min(0.85f, before[2] + 0.2f), Integer.toHexString(iris) + " is not clearly brighter: " + after[2]);
            assertTrue(after[1] >= before[1] + (1 - before[1]) * 0.7f - 0.02f, Integer.toHexString(iris) + " is not more saturated: " + after[1]);
            assertTrue(after[2] <= VampireEyes.GLOW_MAX_BRIGHTNESS + 0.01f, Integer.toHexString(iris) + " as bright as a rank glow");
        }
        for (int rank : new int[] {net.ofatech.supernaturalbloodlines.core.appearance.WolfEyeColour.GOLD, net.ofatech.supernaturalbloodlines.core.appearance.WolfEyeColour.RED,
                net.ofatech.supernaturalbloodlines.core.appearance.WolfEyeColour.BLUE}) {
            assertTrue(net.ofatech.supernaturalbloodlines.core.appearance.FurColours.toHsb(rank)[2] > VampireEyes.GLOW_MAX_BRIGHTNESS, "the rank glow is the brighter step");
        }
        // the full-bright layer of a vampire's flare: its iris pixels only, in the glow colour
        int[] face = new int[64];
        java.util.Arrays.fill(face, 0xFF7A5030);
        FaceMap.Eyes e = FaceMap.STEVE.eyes();
        face[e.row() * 8 + e.leftIris()] = 0xFF2FA8A0;
        face[e.row() * 8 + e.rightIris()] = 0xFF2FA8A0;
        int[] bright = VampireEyes.paint(face, null, FaceMap.STEVE, EyeStyle.IRIS.store(false), false, 0x2FA8A0, VampireEyes.NO_RANK, VampireEyes.Layer.VAMPIRE_BRIGHT);
        int lit = 0;
        for (int px : bright) {
            if (px != 0) {
                assertEquals(VampireEyes.glowColour(0xFF2FA8A0), px);
                lit++;
            }
        }
        assertTrue(lit >= 2, "no iris pixel in the bright layer");
    }

    /** Owner rule: a pure vampire's glow is clearly visible on a dark iris (the owner's dark brown): more saturation and brightness, the same hue, the iris pixels only. */
    @Test
    void aVampiresGlowMakesTheIrisMoreVividInItsOwnHue() {
        int owner = 0xFF47352B;
        int glow = VampireEyes.glowColour(owner);
        float[] before = net.ofatech.supernaturalbloodlines.core.appearance.FurColours.toHsb(owner & 0xFFFFFF);
        float[] after = net.ofatech.supernaturalbloodlines.core.appearance.FurColours.toHsb(glow & 0xFFFFFF);
        assertEquals(before[0], after[0], 0.02f, "the hue changed");
        assertTrue(after[1] >= before[1] + 0.3f && after[2] >= before[2] + 0.35f, "not clearly brighter and more saturated: " + Integer.toHexString(glow));
        assertEquals(0xFF, glow >>> 24);
        int grey = VampireEyes.glowColour(0xFF808080);
        assertTrue((grey >> 16 & 0xFF) == (grey & 0xFF) && (grey >> 8 & 0xFF) == (grey & 0xFF) && (grey & 0xFF) > 0x80, "a grey iris took a hue: " + Integer.toHexString(grey));

        // on the owner's own face (dark brown irises inside grey and white scleras) the glow layer changes the iris pixels and nothing else
        int[] face = {
                0xFF090403, 0xFF090403, 0xFF27110c, 0xFF321a14, 0xFF391f1a, 0xFF2c1611, 0xFF160605, 0xFF080302,
                0xFF050202, 0xFF160605, 0xFF29130f, 0xFF40241d, 0xFF5f3930, 0xFF482922, 0xFF321a14, 0xFF160605,
                0xFF100504, 0xFF29130f, 0xFF0c0403, 0xFF200e09, 0xFF391f1a, 0xFF58342b, 0xFF482922, 0xFF321a14,
                0xFF2e1612, 0xFF5a352d, 0xFFd4795a, 0xFFb75d43, 0xFF130504, 0xFF29130f, 0xFF3f231c, 0xFF482922,
                0xFF472821, 0xFF848687, 0xFF47352b, 0xFFdf886b, 0xFFc8694e, 0xFF47352b, 0xFF848687, 0xFF371c16,
                0xFF5a352d, 0xFFeeede9, 0xFF574034, 0xFFffcca5, 0xFFfea98b, 0xFF574034, 0xFFeeede9, 0xFF5a352d,
                0xFFf29c80, 0xFFffc09e, 0xFFffcda7, 0xFFffd9b4, 0xFFffc9a3, 0xFFffc5a1, 0xFFffae8d, 0xFFcf7456,
                0xFFffbd9b, 0xFFffd3ad, 0xFFffdcb8, 0xFFffe7c3, 0xFFffdeb9, 0xFFffd7b1, 0xFFffcda7, 0xFFfdb08e};
        FaceMap map = FaceMap.of(face, new int[64]);
        int stored = EyeStyle.IRIS_DARK.store(false);
        int[] plain = VampireEyes.paint(face, new int[64], map, stored, false, VampireEyes.NO_RANK, VampireEyes.NO_RANK, VampireEyes.Layer.ALL);
        int[] lit = VampireEyes.paint(face, new int[64], map, stored, false, VampireEyes.NO_RANK, VampireEyes.NO_RANK, VampireEyes.Layer.VAMPIRE_GLOW);
        assertEquals(owner, at(plain, 10, 12));
        assertEquals(glow, at(lit, 10, 12));
        assertEquals(glow, at(lit, 13, 12));
        assertEquals(at(plain, 9, 12), at(lit, 9, 12), "the sclera changed");
        assertEquals(lit(plain), lit(lit));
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

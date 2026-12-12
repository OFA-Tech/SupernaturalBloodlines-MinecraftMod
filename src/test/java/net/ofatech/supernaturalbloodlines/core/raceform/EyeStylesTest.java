package net.ofatech.supernaturalbloodlines.core.raceform;

import static net.ofatech.supernaturalbloodlines.core.raceform.Faces.NO_OVERLAY;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import org.junit.jupiter.api.Test;

/** Which pixel of an eye is the iris and which the sclera, and what each style paints on them, on a skin like the owner's: eyes two rows tall under a dark fringe. */
class EyeStylesTest {
    private static final int BLUE = 0xFF3246A0;
    private static final int WHITE = EyePixel.WHITE;
    private static final int BLACK = EyePixel.DARK;

    /** White on the outside, a blue iris on the inside, rows 5 and 6. */
    private static final int[] WHITE_OUTER = Faces.of("HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "HHH..HHH", "........", ".wb..bw.", ".wb..bw.", "...mm...");
    /** The reverse: the iris on the outside, a white pixel next to the nose. */
    private static final int[] WHITE_INNER = Faces.of("HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "HHH..HHH", "........", ".bw..wb.", ".bw..wb.", "...mm...");
    /** Both pixels dark and alike: no white to tell the sclera by. */
    private static final int[] ALL_DARK = Faces.of("HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "HHH..HHH", "........", ".dd..dd.", ".dd..dd.", "...mm...");
    /** One pixel per eye. */
    private static final int[] ONE_PIXEL = Faces.of("HHHHHHHH", "HHHHHHHH", "........", "........", "..b..b..", "........", "...mm...", "........");

    private static FaceMap map(int[] face) {
        return FaceMap.of(face, NO_OVERLAY);
    }

    private static int at(int[] mask, int faceX, int faceY) {
        return mask[(8 + faceY) * 64 + 8 + faceX];
    }

    private static int[] paint(int[] face, EyeStyle style, boolean dark, FaceFit fit) {
        return VampireEyes.paint(face, NO_OVERLAY, map(face).fitted(fit), style.store(dark), false, VampireEyes.NO_RANK, VampireEyes.NO_RANK);
    }

    private static int[] paint(int[] face, EyeStyle style) {
        return paint(face, style, false, FaceFit.AUTO);
    }

    // ---- which pixel is the iris ----------------------------------------------------------------------------------------------------------------

    @Test
    void aTwoPixelEyeWithAWhiteOuterAndADarkInnerPixelHasItsIrisInside() {
        FaceMap.Eyes e = map(WHITE_OUTER).eyes();
        assertEquals(1, e.leftSclera());
        assertEquals(2, e.leftIris());
        assertEquals(5, e.rightIris());
        assertEquals(6, e.rightSclera());
        assertArrayEquals(new int[] {2, 5}, e.irisColumns());
        assertArrayEquals(new int[] {1, 6}, e.scleraColumns());
        assertFalse(e.irisFillsEye());
    }

    @Test
    void aWhitePixelNextToTheNoseMakesTheOuterPixelTheIris() {
        FaceMap.Eyes e = map(WHITE_INNER).eyes();
        assertEquals(2, e.leftSclera());
        assertEquals(1, e.leftIris());
        assertEquals(5, e.rightSclera());
        assertEquals(6, e.rightIris());
    }

    @Test
    void withNoWhiteTheOuterPixelIsTheSclera() {
        FaceMap.Eyes e = map(ALL_DARK).eyes();
        assertEquals(1, e.leftSclera());
        assertEquals(2, e.leftIris());
    }

    @Test
    void aOnePixelEyeIsAllIris() {
        FaceMap.Eyes e = map(ONE_PIXEL).eyes();
        assertArrayEquals(new int[] {2, 5}, e.irisColumns());
        assertEquals(0, e.scleraColumns().length);
    }

    // ---- the player's correction ----------------------------------------------------------------------------------------------------------------

    @Test
    void theIrisSideOfFaceFitMovesTheIrisToTheInnerOrTheOuterPixel() {
        FaceMap outer = map(WHITE_OUTER).fitted(FaceFit.AUTO.with(FaceFit.IRIS_SIDE, FaceFit.IRIS_OUTER));
        assertArrayEquals(new int[] {1, 6}, outer.eyes().irisColumns(), "outer: the pixel that was white is now the iris");
        assertArrayEquals(new int[] {2, 5}, outer.eyes().scleraColumns());
        FaceMap inner = map(WHITE_INNER).fitted(FaceFit.AUTO.with(FaceFit.IRIS_SIDE, FaceFit.IRIS_INNER));
        assertArrayEquals(new int[] {2, 5}, inner.eyes().irisColumns());
        assertArrayEquals(new int[] {1, 6}, inner.eyes().scleraColumns());
    }

    @Test
    void aCentreIrisOrAnIrisTwoPixelsWideFillsTheEyeAndLeavesNoSclera() {
        for (FaceFit fit : new FaceFit[] {FaceFit.AUTO.with(FaceFit.IRIS_SIDE, FaceFit.IRIS_CENTRE), FaceFit.AUTO.with(FaceFit.IRIS_WIDTH, 2)}) {
            FaceMap.Eyes e = map(WHITE_OUTER).fitted(fit).eyes();
            assertTrue(e.irisFillsEye());
            assertArrayEquals(new int[] {1, 2, 5, 6}, e.irisColumns());
            assertEquals(0, e.scleraColumns().length);
        }
    }

    @Test
    void anIrisOnePixelWideKeepsTheFoundSideAndAutoChangesNothing() {
        FaceMap found = map(WHITE_OUTER);
        assertEquals(found, found.fitted(FaceFit.AUTO));
        assertEquals(found.eyes(), found.fitted(FaceFit.AUTO.with(FaceFit.IRIS_WIDTH, 1)).eyes());
    }

    @Test
    void theIrisSettingsFollowTheEyesWhenFaceFitMovesThem() {
        FaceMap.Eyes e = map(WHITE_OUTER).fitted(FaceFit.AUTO.with(FaceFit.EYE_ROW, -1).with(FaceFit.IRIS_SIDE, FaceFit.IRIS_OUTER)).eyes();
        assertEquals(4, e.row());
        assertArrayEquals(new int[] {1, 6}, e.irisColumns());
    }

    @Test
    void aOnePixelEyeHasNoSideToChoose() {
        FaceMap.Eyes e = map(ONE_PIXEL).fitted(FaceFit.AUTO.with(FaceFit.IRIS_SIDE, FaceFit.IRIS_OUTER)).eyes();
        assertArrayEquals(new int[] {2, 5}, e.irisColumns());
    }

    // ---- what each style paints -----------------------------------------------------------------------------------------------------------------

    @Test
    void irisColourWhiteScleraPaintsTheIrisInItsColourAndTheWhiteOnTheOutsideTwoRowsTall() {
        int[] m = paint(WHITE_OUTER, EyeStyle.IRIS_WHITE);
        for (int row : new int[] {5, 6}) {
            assertEquals(BLUE, at(m, 2, row));
            assertEquals(BLUE, at(m, 5, row));
            assertEquals(WHITE, at(m, 1, row));
            assertEquals(WHITE, at(m, 6, row));
        }
        assertEquals(0, at(m, 2, 4), "nothing on the row above the eyes, nor on the fringe");
        assertEquals(0, at(m, 2, 3));
        assertEquals(0, at(m, 3, 5), "nor between the eyes");
    }

    @Test
    void irisColourDarkScleraPaintsTheOutsideBlack() {
        int[] m = paint(WHITE_OUTER, EyeStyle.IRIS_DARK);
        assertEquals(BLUE, at(m, 2, 5));
        assertEquals(BLACK, at(m, 1, 5));
        assertEquals(BLACK, at(m, 6, 6));
    }

    @Test
    void whiteIrisColourScleraIsTheReverse() {
        int[] m = paint(WHITE_OUTER, EyeStyle.WHITE_IRIS);
        assertEquals(WHITE, at(m, 2, 5));
        assertEquals(WHITE, at(m, 5, 6));
        assertEquals(BLUE, at(m, 1, 5), "the sclera takes the eye's colour");
        assertEquals(BLUE, at(m, 6, 6));
    }

    @Test
    void fullColourPaintsBothPixelsInTheColour() {
        int[] m = paint(WHITE_OUTER, EyeStyle.FULL);
        for (int x : new int[] {1, 2, 5, 6}) {
            assertEquals(BLUE, at(m, x, 5), "column " + x);
            assertEquals(BLUE, at(m, x, 6), "column " + x);
        }
    }

    @Test
    void theSlitIsAColouredIrisOnAColouredScleraAndTheLowerPixelOfATallIrisIsThePupil() {
        int[] m = paint(WHITE_OUTER, EyeStyle.SLIT);
        assertEquals(BLUE, at(m, 2, 5));
        assertEquals(EyePixel.DARK, at(m, 2, 6), "two rows tall, one pixel wide: the lower pixel is the pupil");
        assertEquals(EyePixel.DARK, at(m, 5, 6));
        assertEquals(BLUE, at(m, 1, 5));
        assertEquals(BLUE, at(m, 6, 6));
        int[] wide = paint(WHITE_OUTER, EyeStyle.SLIT, false, FaceFit.AUTO.with(FaceFit.IRIS_WIDTH, 2));
        assertEquals(EyePixel.DARK, at(wide, 2, 5), "an iris two wide: the inner pixel is the pupil in both rows");
        assertEquals(EyePixel.DARK, at(wide, 2, 6));
        assertEquals(BLUE, at(wide, 1, 5), "the outer pixel is iris colour");
    }

    @Test
    void onlyTheSlitStyleHasAPupil() {
        for (EyeStyle s : EyeStyle.values()) {
            if (s == EyeStyle.SLIT) {
                continue;
            }
            for (FaceFit fit : new FaceFit[] {FaceFit.AUTO, FaceFit.AUTO.with(FaceFit.IRIS_WIDTH, 2)}) {
                int[] m = paint(WHITE_OUTER, s, false, fit);
                for (int px : m) {
                    assertTrue(px != EyePixel.DARK || s == EyeStyle.IRIS_DARK, s + " has a pupil-dark pixel");
                }
            }
        }
    }

    @Test
    void theGlowingLayerHoldsTheIrisOnlyAndTheFlatLayerEverythingElse() {
        for (EyeStyle s : EyeStyle.values()) {
            FaceMap map = map(WHITE_OUTER);
            int[] all = VampireEyes.paint(WHITE_OUTER, NO_OVERLAY, map, s.store(false), false, VampireEyes.NO_RANK, VampireEyes.NO_RANK, VampireEyes.Layer.ALL);
            int[] bright = VampireEyes.paint(WHITE_OUTER, NO_OVERLAY, map, s.store(false), false, VampireEyes.NO_RANK, VampireEyes.NO_RANK, VampireEyes.Layer.BRIGHT);
            int[] flat = VampireEyes.paint(WHITE_OUTER, NO_OVERLAY, map, s.store(false), false, VampireEyes.NO_RANK, VampireEyes.NO_RANK, VampireEyes.Layer.FLAT);
            for (int i = 0; i < all.length; i++) {
                assertEquals(all[i], bright[i] | flat[i], s + " pixel " + i);
                assertTrue(bright[i] == 0 || flat[i] == 0, s + " pixel " + i + " is in both layers");
                if (bright[i] != 0) {
                    int fx = i % 64 - 8;
                    assertTrue(fx == 2 || fx == 5, s + ": a glowing pixel at column " + fx + " is not an iris pixel");
                }
            }
        }
    }

    @Test
    void theIrisStyleLeavesTheSclera() {
        int[] m = paint(WHITE_OUTER, EyeStyle.IRIS);
        assertEquals(BLUE, at(m, 2, 5));
        assertEquals(0, at(m, 1, 5), "the sclera is the skin's own");
    }

    @Test
    void darkMakesTheColourDarkerButNotTheWhiteOrTheBlack() {
        int dark = VampireEyes.darken(BLUE);
        int[] white = paint(WHITE_OUTER, EyeStyle.IRIS_WHITE, true, FaceFit.AUTO);
        assertEquals(dark, at(white, 2, 5));
        assertEquals(WHITE, at(white, 1, 5));
        int[] full = paint(WHITE_OUTER, EyeStyle.FULL, true, FaceFit.AUTO);
        assertEquals(dark, at(full, 1, 5));
        assertEquals(dark, at(full, 2, 5));
    }

    @Test
    void aOnePixelEyeIsPaintedAsItsIrisInEveryStyle() {
        for (EyeStyle s : new EyeStyle[] {EyeStyle.IRIS, EyeStyle.IRIS_WHITE, EyeStyle.IRIS_DARK, EyeStyle.FULL, EyeStyle.SLIT}) {
            int[] m = paint(ONE_PIXEL, s);
            assertEquals(BLUE, at(m, 2, 4), s.name());
            assertEquals(BLUE, at(m, 5, 4), s.name());
            assertEquals(0, at(m, 1, 4), s.name() + " paints nothing next to a one-pixel eye");
        }
        assertEquals(WHITE, at(paint(ONE_PIXEL, EyeStyle.WHITE_IRIS), 2, 4));
    }

    @Test
    void anIrisThatFillsTheEyeHasNoScleraSoTheWhiteStylesPaintIrisOnly() {
        FaceFit fill = FaceFit.AUTO.with(FaceFit.IRIS_WIDTH, 2);
        int[] m = paint(WHITE_OUTER, EyeStyle.IRIS_WHITE, false, fill);
        for (int x : new int[] {1, 2, 5, 6}) {
            assertEquals(BLUE, at(m, x, 5), "column " + x);
        }
        assertEquals(WHITE, at(paint(WHITE_OUTER, EyeStyle.WHITE_IRIS, false, fill), 1, 5));
    }

    @Test
    void theOuterIrisCorrectionPaintsTheStylesTheOtherWay() {
        int[] m = paint(WHITE_OUTER, EyeStyle.IRIS_DARK, false, FaceFit.AUTO.with(FaceFit.IRIS_SIDE, FaceFit.IRIS_OUTER));
        assertEquals(BLACK, at(m, 2, 5), "the inside is now the sclera");
        assertEquals(WHITE, at(m, 1, 5), "the outside is the iris, in the colour the skin has there (here it is white)");
    }

    @Test
    void aWerewolfRanksColourAndRingGoOnTheStyles() {
        int gold = 0xFFC21A;
        int rim = 0xCC9B15;
        int[] dark = VampireEyes.paint(WHITE_OUTER, NO_OVERLAY, map(WHITE_OUTER), EyeStyle.IRIS_DARK.store(false), false, gold, rim);
        assertEquals(0xFF000000 | gold, at(dark, 2, 5));
        assertEquals(BLACK, at(dark, 1, 5));
        int[] full = VampireEyes.paint(WHITE_OUTER, NO_OVERLAY, map(WHITE_OUTER), EyeStyle.FULL.store(false), false, gold, rim);
        assertEquals(0xFF000000 | gold, at(full, 2, 5));
        assertEquals(0xFF000000 | rim, at(full, 1, 5), "a coloured sclera takes the ring colour (lit like the skin, not bright)");
        int[] iris = VampireEyes.paint(WHITE_OUTER, NO_OVERLAY, map(WHITE_OUTER), EyeStyle.IRIS.store(false), false, gold, rim);
        assertEquals(0, at(iris, 1, 5), "the iris style leaves the sclera alone: the glow colour never bleeds onto it");
    }

    @Test
    void noStyleTouchesTheFringeOrAnyPixelThatIsNotAnEyePixel() {
        for (EyeStyle s : EyeStyle.values()) {
            int[] m = paint(WHITE_OUTER, s, false, FaceFit.AUTO);
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    if (m[y * 64 + x] != 0) {
                        int fx = x - 8;
                        int fy = y - 8;
                        assertTrue(fx >= 1 && fx <= 6 && (fy == 5 || fy == 6) && fx != 3 && fx != 4, s + " painted " + fx + "," + fy);
                    }
                }
            }
        }
    }
}

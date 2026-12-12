package net.ofatech.supernaturalbloodlines.core.raceform;

import static net.ofatech.supernaturalbloodlines.core.raceform.Faces.NO_OVERLAY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.TreeSet;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import org.junit.jupiter.api.Test;

class VampireFaceTest {
    private static final int RED = 0xFFC01020;
    private static final int FACE_X = 8;
    private static final int FACE_Y = 8;

    /** A 64x64 texture from face pixels "x,y" (face coordinates, as Vampirism's textures are made for Steve's face). */
    private static int[] texture(String... pixels) {
        int[] t = new int[64 * 64];
        for (String p : pixels) {
            String[] xy = p.split(",");
            t[(FACE_Y + Integer.parseInt(xy[1])) * 64 + FACE_X + Integer.parseInt(xy[0])] = RED;
        }
        return t;
    }

    /** The lit pixels of a mask as face coordinates "x,y" (hat layer's face when {@code dx} is 40). */
    private static Set<String> lit(int[] mask, int dx) {
        Set<String> out = new TreeSet<>();
        for (int i = 0; i < mask.length; i++) {
            int x = i % 64;
            int y = i / 64;
            if (mask[i] != 0 && x >= dx && x < dx + 8 && y >= FACE_Y && y < FACE_Y + 8) {
                out.add((x - dx) + "," + (y - FACE_Y));
            }
        }
        return out;
    }

    private static Set<String> lit(int[] mask) {
        return lit(mask, FACE_X);
    }

    private static FaceMap map(int[] face) {
        return FaceMap.of(face, NO_OVERLAY);
    }

    private static final int[] EYES0 = texture("1,4", "2,4", "5,4", "6,4");
    private static final int[] EYES4 = texture("1,4", "2,4", "5,4", "6,4", "1,5", "2,5", "5,5", "6,5");

    @Test
    void onSteveTheEyesStayWhereVampirismMadeThem() {
        assertEquals(Set.of("1,4", "2,4", "5,4", "6,4"), lit(VampireFace.eyes(EYES0, map(Faces.STEVE), false, false)));
        assertEquals(Set.of("1,4", "2,4", "5,4", "6,4", "1,5", "2,5", "5,5", "6,5"), lit(VampireFace.eyes(EYES4, map(Faces.STEVE), false, false)));
    }

    @Test
    void theOwnersSkinGetsTheRedEyesOnItsOwnEyesNotInTheFringe() {
        int[] skin = Faces.FRINGE_LOW_EYES;
        FaceMap m = map(skin);
        assertEquals(5, m.eyes().row());
        Set<String> mask = lit(VampireFace.eyes(EYES0, m, false, false));
        assertEquals(Set.of("1,5", "2,5", "5,5", "6,5"), mask);
        assertTrue(mask.stream().noneMatch(p -> p.endsWith(",4")), "nothing is left on Steve's row, where this skin has its fringe");
        for (String p : mask) {
            String[] xy = p.split(",");
            int under = skin[Integer.parseInt(xy[1]) * 8 + Integer.parseInt(xy[0])];
            assertTrue(under != Faces.SKIN && under != Faces.colour('H'), p + " is a pixel of the skin's own eye, not skin or fringe");
        }
    }

    @Test
    void aTwoRowDesignMovesDownAsAWhole() {
        FaceMap m = map(Faces.FRINGE_LOW_EYES);
        assertEquals(Set.of("1,5", "2,5", "5,5", "6,5", "1,6", "2,6", "5,6", "6,6"), lit(VampireFace.eyes(EYES4, m, false, false)));
    }

    @Test
    void aOneRowDesignGrowsToTheTwoRowsOfTheSkinsEyes() {
        FaceMap m = map(Faces.of("HHHHHHHH", "HHHHHHHH", "H......H", "........", ".wb..bw.", ".wb..bw.", "........", "...mm..."));
        assertEquals(2, m.eyes().height());
        assertEquals(Set.of("1,4", "2,4", "5,4", "6,4", "1,5", "2,5", "5,5", "6,5"), lit(VampireFace.eyes(EYES0, m, false, false)));
    }

    @Test
    void aTwoRowDesignIsOnlyCutToOneRowWhenThePlayerAsksForOne() {
        FaceMap steve = map(Faces.STEVE);
        assertEquals(8, lit(VampireFace.eyes(EYES4, steve, false, false)).size());
        assertEquals(Set.of("1,4", "2,4", "5,4", "6,4"), lit(VampireFace.eyes(EYES4, steve.fitted(new net.ofatech.supernaturalbloodlines.core.appearance.FaceFit(0, 0, 0, 0, 0, 0, 0, 0, 1)), true, false)));
    }

    @Test
    void aDesignOnARowOtherThanTheEyeRowKeepsItsOffsetFromTheEyes() {
        int[] below = texture("1,5", "2,5", "5,5", "6,5");
        assertEquals(Set.of("1,6", "2,6", "5,6", "6,6"), lit(VampireFace.eyes(below, map(Faces.FRINGE_LOW_EYES), false, false)));
        int[] above = texture("1,3", "2,3", "5,3", "6,3");
        assertEquals(Set.of("1,4", "2,4", "5,4", "6,4"), lit(VampireFace.eyes(above, map(Faces.FRINGE_LOW_EYES), false, false)), "above Steve's eyes stays above the skin's");
    }

    @Test
    void aDesignThatWouldLeaveTheFaceIsKeptOnIt() {
        FaceMap low = map(Faces.of("HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "........", "........", ".wb..bw.", "........"));
        assertEquals(6, low.eyes().row());
        int[] tall = texture("1,5", "2,5", "5,5", "6,5", "1,6", "2,6", "5,6", "6,6");
        Set<String> mask = lit(VampireFace.eyes(tall, low, false, false));
        assertEquals(Set.of("1,6", "2,6", "5,6", "6,6", "1,7", "2,7", "5,7", "6,7"), mask, "two rows at the bottom: all eight pixels kept");
    }

    @Test
    void eyesOnePixelWideTakeTheDesignsInnerPixel() {
        FaceMap m = map(Faces.of("HHHHHHHH", "HHHHHHHH", "........", "........", "..d..d..", "........", "...mm...", "........"));
        assertEquals(1, m.eyes().width());
        assertEquals(Set.of("2,4", "5,4"), lit(VampireFace.eyes(EYES0, m, false, false)), "the two pixels of each eye land on the one pixel it has");
    }

    @Test
    void eyesFartherApartOrCloserMoveEachHalfOnItsOwn() {
        FaceMap m = map(Faces.STEVE).fitted(new net.ofatech.supernaturalbloodlines.core.appearance.FaceFit(0, 1, 0, 0, 0, 0, 0, 0));
        assertEquals(Set.of("0,4", "1,4", "6,4", "7,4"), lit(VampireFace.eyes(EYES0, m, false, false)));
    }

    @Test
    void whenTheHatLayerHoldsTheEyesTheMaskIsInItsPlace() {
        int[] shades = Faces.of("xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xkkxxkkx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx");
        FaceMap m = FaceMap.of(Faces.STEVE, shades);
        assertTrue(m.eyesOnOverlay());
        int[] mask = VampireFace.eyes(EYES0, m, false, m.eyesOnOverlay());
        assertEquals(Set.of("1,4", "2,4", "5,4", "6,4"), lit(mask, 40));
        assertEquals(Set.of(), lit(mask, 8), "and nothing on the face under it");
    }

    @Test
    void whatVampirismDrawsAwayFromTheFaceFrontIsKept() {
        int[] t = texture("1,4");
        t[5 * 64 + 20] = RED;
        int[] mask = VampireFace.eyes(t, map(Faces.FRINGE_LOW_EYES), false, false);
        assertEquals(RED, mask[5 * 64 + 20]);
        assertEquals(Set.of("1,5"), lit(mask));
    }

    @Test
    void anEmptyOrWrongSizedTextureGivesAnEmptyMask() {
        assertEquals(Set.of(), lit(VampireFace.eyes(new int[64 * 64], map(Faces.STEVE), false, false)));
        assertEquals(Set.of(), lit(VampireFace.eyes(null, map(Faces.STEVE), false, false)));
        assertEquals(Set.of(), lit(VampireFace.fangs(new int[10], map(Faces.STEVE), false)));
    }

    // ---- fangs --------------------------------------------------------------------------------------------------------------------------------

    private static final int[] FANGS0 = texture("2,6", "3,6", "4,6");
    private static final int[] FANGS3 = texture("2,6", "3,6", "4,6", "5,6", "2,7", "3,7", "4,7", "5,7");

    @Test
    void onSteveTheFangsStayOnTheMouthRow() {
        assertEquals(Set.of("2,6", "3,6", "4,6"), lit(VampireFace.fangs(FANGS0, map(Faces.STEVE), false)));
    }

    @Test
    void theFangsFollowAMouthThatSitsLower() {
        FaceMap m = map(Faces.FRINGE_LOW_EYES);
        assertEquals(7, m.mouth().row());
        assertEquals(Set.of("2,7", "3,7", "4,7"), lit(VampireFace.fangs(FANGS0, m, false)));
        assertEquals(Set.of("2,7", "3,7", "4,7", "5,7"), lit(VampireFace.fangs(texture("2,6", "3,6", "4,6", "5,6"), m, false)));
        assertEquals(Set.of("2,7", "3,7", "4,7", "5,7"), lit(VampireFace.fangs(FANGS3, m, false)),
                "a two-row design goes down with the mouth; its lower row falls off the chin instead of the whole design being kept back on Steve's row");
    }

    @Test
    void theFangsFollowAMouthThatSitsToOneSide() {
        FaceMap m = map(Faces.of("HHHHHHHH", "HHHHHHHH", "........", "........", ".wb..bw.", "........", "....mm..", "........"));
        assertEquals(4, m.mouth().x0());
        assertEquals(Set.of("3,6", "4,6", "5,6"), lit(VampireFace.fangs(FANGS0, m, false)), "a mouth one pixel to the right takes the fangs with it");
        FaceMap far = map(Faces.of("HHHHHHHH", "HHHHHHHH", "........", "........", ".wb..bw.", "........", "...mmm..", "........"));
        assertEquals(Set.of("3,6", "4,6", "5,6"), lit(VampireFace.fangs(FANGS0, far, false)), "a three-pixel mouth takes the three fangs under it, half a pixel rounded outward");
    }

    /** A skin whose mouth is one row lower and two pixels left of Steve's: mouth on row 7, x 1 and 2. */
    private static final FaceMap LOW_LEFT_MOUTH = new FaceMap(FaceMap.STEVE.eyes(), new FaceMap.Mouth(true, 7, 1, 2), java.util.Optional.empty(), -1, FaceMap.STEVE.skin(), false, false, 0L);

    @Test
    void fangsLandUnderAMouthOneRowLowerAndTwoPixelsLeft() {
        assertEquals(Set.of("0,7", "1,7", "2,7"), lit(VampireFace.fangs(FANGS0, LOW_LEFT_MOUTH, false)));
        assertEquals(Set.of("0,7", "1,7", "2,7", "3,7"), lit(VampireFace.fangs(texture("2,6", "3,6", "4,6", "5,6"), LOW_LEFT_MOUTH, false)));
        assertEquals(Set.of("0,7", "1,7", "2,7", "3,7"), lit(VampireFace.fangs(FANGS3, LOW_LEFT_MOUTH, false)), "the row that hangs below the mouth is off the chin");
    }

    @Test
    void theMouthNudgesOfFaceFitMoveTheFangs() {
        FaceMap steve = FaceMap.STEVE;
        assertEquals(Set.of("2,6", "3,6", "4,6"), lit(VampireFace.fangs(FANGS0, steve, false)));
        assertEquals(Set.of("2,5", "3,5", "4,5"), lit(VampireFace.fangs(FANGS0, steve.fitted(FaceFit.AUTO.with(FaceFit.MOUTH_ROW, -1)), false)), "mouth row -1");
        assertEquals(Set.of("2,7", "3,7", "4,7"), lit(VampireFace.fangs(FANGS0, steve.fitted(FaceFit.AUTO.with(FaceFit.MOUTH_ROW, 1)), false)), "mouth row +1");
        assertEquals(Set.of("0,6", "1,6", "2,6"), lit(VampireFace.fangs(FANGS0, steve.fitted(FaceFit.AUTO.with(FaceFit.MOUTH_X, -2)), false)), "mouth x -2");
        assertEquals(Set.of("1,7", "2,7", "3,7"), lit(VampireFace.fangs(FANGS0, steve.fitted(FaceFit.AUTO.with(FaceFit.MOUTH_ROW, 1).with(FaceFit.MOUTH_X, -1)), false)), "both together");
        FaceMap lowLeftNudged = LOW_LEFT_MOUTH.fitted(FaceFit.AUTO.with(FaceFit.MOUTH_ROW, -2).with(FaceFit.MOUTH_X, 2));
        assertEquals(Set.of("2,5", "3,5", "4,5"), lit(VampireFace.fangs(FANGS0, lowLeftNudged, false)), "nudged back to Steve's x, two rows up from the low mouth");
    }

    @Test
    void tusksAndMandiblesFollowTheFittedMouthSideways() {
        assertEquals(0f, FaceOffsets.of(FaceMap.STEVE).mouthDx());
        assertEquals(-2f, FaceOffsets.of(LOW_LEFT_MOUTH).mouthDx());
        assertEquals(1f, FaceOffsets.of(FaceMap.STEVE.fitted(FaceFit.AUTO.with(FaceFit.MOUTH_X, 1))).mouthDx());
        assertEquals(1f, FaceOffsets.of(LOW_LEFT_MOUTH).mouthDy());
    }

    @Test
    void aMouthTwoPixelsOffCentreIsFoundAndTheFangsGoUnderIt() {
        FaceMap m = map(Faces.of("HHHHHHHH", "HHHHHHHH", "........", "........", ".wb..bw.", "........", "........", ".mm....."));
        assertTrue(m.mouth().found());
        assertEquals(7, m.mouth().row());
        assertEquals(1, m.mouth().x0());
        assertEquals(Set.of("0,7", "1,7", "2,7"), lit(VampireFace.fangs(FANGS0, m, false)));
    }

    @Test
    void theFangPixelsOnTheEyeRowsMoveWithTheEyesNotTheMouth() {
        int[] odd = texture("1,4", "2,4", "3,6");
        FaceMap m = map(Faces.FRINGE_LOW_EYES);
        assertEquals(Set.of("1,5", "2,5", "3,7"), lit(VampireFace.fangs(odd, m, false)));
    }

    @Test
    void fangsGoOnTheHatLayerWhenItCoversTheMouth() {
        int[] shades = Faces.of("xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxmmxxx", "xxxxxxxx");
        FaceMap m = FaceMap.of(Faces.STEVE, shades);
        assertTrue(VampireFace.mouthOnOverlay(m));
        assertEquals(Set.of("2,6", "3,6", "4,6"), lit(VampireFace.fangs(FANGS0, m, true), 40));
        assertFalse(VampireFace.mouthOnOverlay(map(Faces.STEVE)));
    }
}

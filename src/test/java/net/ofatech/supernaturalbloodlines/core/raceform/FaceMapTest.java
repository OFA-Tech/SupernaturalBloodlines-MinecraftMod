package net.ofatech.supernaturalbloodlines.core.raceform;

import static net.ofatech.supernaturalbloodlines.core.raceform.Faces.NO_OVERLAY;
import static net.ofatech.supernaturalbloodlines.core.raceform.Faces.of;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class FaceMapTest {
    private static FaceMap map(int[] face) {
        return FaceMap.of(face, NO_OVERLAY);
    }

    @Test
    void steveGivesTheDefaultEyesMouthAndHairLine() {
        FaceMap m = map(Faces.STEVE);
        assertTrue(m.eyes().found());
        assertEquals(4, m.eyes().row());
        assertEquals(1, m.eyes().leftX());
        assertEquals(5, m.eyes().rightX());
        assertEquals(2, m.eyes().width());
        assertEquals(1, m.eyes().leftSclera());
        assertEquals(2, m.eyes().leftIris());
        assertEquals(5, m.eyes().rightIris());
        assertEquals(6, m.eyes().rightSclera());
        assertTrue(m.mouth().found());
        assertEquals(6, m.mouth().row());
        assertEquals(3, m.mouth().x0());
        assertEquals(4, m.mouth().x1());
        assertEquals(1, m.hairLine());
        assertEquals(Faces.SKIN, m.skin());
        assertEquals(Optional.empty(), m.brows());
        assertFalse(m.eyesOnOverlay());
        assertFalse(m.hatHair());
    }

    @Test
    void eyesOneRowLowerBehindAPartedFringe() {
        FaceMap m = map(Faces.FRINGE_LOW_EYES);
        assertTrue(m.eyes().found());
        assertEquals(5, m.eyes().row(), "the eyes are on the sixth row");
        assertEquals(1, m.eyes().leftX());
        assertEquals(3, m.hairLine(), "the fringe covers rows 0 to 3, a parted row included");
        assertEquals(7, m.mouth().row());
    }

    @Test
    void eyesRightUnderAFullFringeAreNotTakenForHair() {
        FaceMap m = map(of("HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "HHHHHHHH", ".wb..bw.", "........", "...mm...", "........"));
        assertEquals(3, m.hairLine());
        assertEquals(4, m.eyes().row());
        assertTrue(m.eyes().found());
    }

    @Test
    void sideburnsDoNotHideTheEyes() {
        FaceMap m = map(of("HHHHHHHH", "HHHHHHHH", "H......H", "H......H", "Hwb..bwH", "H......H", "H..mm..H", "........"));
        assertTrue(m.eyes().found());
        assertEquals(4, m.eyes().row());
        assertEquals(1, m.eyes().leftX());
    }

    @Test
    void anOverlayThatCoversTheEyesIsWhereTheyAre() {
        int[] shades = of("xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xkkxxkkx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx");
        FaceMap m = FaceMap.of(Faces.STEVE, shades);
        assertTrue(m.eyes().found());
        assertEquals(4, m.eyes().row());
        assertTrue(m.eyesOnOverlay(), "the eye pixels are the overlay's");
        assertEquals(1, m.eyes().leftSclera(), "no whites: the outer pixel is the black, the inner the iris");
        assertEquals(2, m.eyes().leftIris());
        assertTrue(m.covered(1, 4) && m.covered(6, 4) && !m.covered(3, 4));
    }

    @Test
    void anOverlayOverOtherPixelsLeavesTheEyesOnTheFace() {
        int[] cap = of("HHHHHHHH", "HHHHHHHH", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx");
        FaceMap m = FaceMap.of(Faces.STEVE, cap);
        assertFalse(m.eyesOnOverlay());
        assertTrue(m.hatHair(), "a hat layer of hair over the top row lifts what sits on the head");
        assertEquals(1, m.hairLine());
    }

    @Test
    void hairOnlyOnTheHatLayerStillCountsForTheHairLine() {
        int[] skinFace = of("........", "........", "........", "........", ".wb..bw.", "........", "...mm...", "........");
        int[] hat = of("HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx");
        FaceMap m = FaceMap.of(skinFace, hat);
        assertEquals(2, m.hairLine());
        assertEquals(4, m.eyes().row());
    }

    @Test
    void eyesWithoutWhitesOneAndTwoPixelsWide() {
        FaceMap one = map(of("HHHHHHHH", "HHHHHHHH", "........", "........", "..d..d..", "........", "...mm...", "........"));
        assertTrue(one.eyes().found());
        assertEquals(1, one.eyes().width());
        assertEquals(2, one.eyes().leftIris());
        assertEquals(-1, one.eyes().leftSclera());
        assertEquals(5, one.eyes().rightIris());
        assertEquals(-1, one.eyes().rightSclera());
        FaceMap two = map(of("HHHHHHHH", "HHHHHHHH", "........", "........", ".dd..dd.", "........", "...mm...", "........"));
        assertEquals(2, two.eyes().width());
        assertEquals(1, two.eyes().leftSclera(), "dark both: the outer pixel is the sclera");
        assertEquals(2, two.eyes().leftIris());
        assertEquals(5, two.eyes().rightIris());
        assertEquals(6, two.eyes().rightSclera());
    }

    @Test
    void theBrighterPixelOfAnEyeIsItsScleraWhicheverSide() {
        FaceMap m = map(of("HHHHHHHH", "HHHHHHHH", "........", "........", ".bw..wb.", "........", "...mm...", "........"));
        assertEquals(2, m.eyes().leftSclera());
        assertEquals(1, m.eyes().leftIris());
        assertEquals(5, m.eyes().rightSclera());
        assertEquals(6, m.eyes().rightIris());
    }

    @Test
    void browsAboveTheEyesAreFoundAndNeverTakenForThem() {
        FaceMap m = map(of("HHHHHHHH", "HHHHHHHH", "........", ".hh..hh.", ".wb..bw.", "........", "...mm...", "........"));
        assertEquals(4, m.eyes().row());
        assertTrue(m.brows().isPresent());
        assertEquals(3, m.brows().get().row());
        assertEquals(1, m.brows().get().leftX());
        assertEquals(2, m.brows().get().width());
    }

    @Test
    void blushIsNotAnEyeAndNotAMouth() {
        FaceMap m = map(of("HHHHHHHH", "HHHHHHHH", "H......H", "........", ".wb..bw.", ".pp..pp.", "........", "........"));
        assertEquals(4, m.eyes().row());
        assertFalse(m.mouth().found());
    }

    @Test
    void aMouthIsFoundWhereverItIsAndHowWideItIs() {
        FaceMap wide = map(of("HHHHHHHH", "HHHHHHHH", "........", "........", ".wb..bw.", "........", "..mmmm..", "........"));
        assertTrue(wide.mouth().found());
        assertEquals(6, wide.mouth().row());
        assertEquals(2, wide.mouth().x0());
        assertEquals(5, wide.mouth().x1());
        FaceMap faint = map(of("HHHHHHHH", "HHHHHHHH", "........", "........", ".wb..bw.", "........", "........", "...ff..."));
        assertTrue(faint.mouth().found());
        assertEquals(7, faint.mouth().row());
    }

    @Test
    void aBeardAcrossTheWholeJawIsNotAMouth() {
        FaceMap m = map(of("HHHHHHHH", "HHHHHHHH", "........", "........", ".wb..bw.", "........", ".HHHHHH.", ".HHHHHH."));
        assertFalse(m.mouth().found());
    }

    @Test
    void noMouthFallsBackToTwoRowsUnderTheEyes() {
        FaceMap m = map(of("HHHHHHHH", "HHHHHHHH", "........", "........", ".wb..bw.", "........", "........", "........"));
        assertFalse(m.mouth().found());
        assertEquals(6, m.mouth().row());
        assertEquals(3, m.mouth().x0());
        assertEquals(4, m.mouth().x1());
    }

    @Test
    void eyesTwoRowsTallAreFoundAsTwoFromTheirTopRow() {
        FaceMap m = map(of("HHHHHHHH", "HHHHHHHH", "H......H", "........", ".wb..bw.", ".wb..bw.", "........", "...mm..."));
        assertTrue(m.eyes().found());
        assertEquals(4, m.eyes().row(), "the top of the pair, not the lower row a tie lands on");
        assertEquals(2, m.eyes().height());
        assertEquals(1, m.eyes().leftX());
        assertEquals(7, m.mouth().row());
    }

    @Test
    void eyesOneRowTallStayOneRowAndTheMouthOneRowBelowIsNotTaken() {
        assertEquals(1, map(Faces.STEVE).eyes().height());
        assertEquals(1, map(Faces.FRINGE_LOW_EYES).eyes().height());
        assertEquals(1, FaceMap.STEVE.eyes().height());
    }

    @Test
    void lowTwoRowEyesBehindAFringeKeepBothRows() {
        FaceMap m = map(of("HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "HHH..HHH", "........", "........", ".wb..bw.", ".wb..bw."));
        assertEquals(6, m.eyes().row());
        assertEquals(2, m.eyes().height());
    }

    @Test
    void aBlankFaceFallsBackToSteve() {
        FaceMap m = map(of("........", "........", "........", "........", "........", "........", "........", "........"));
        assertFalse(m.eyes().found());
        assertEquals(FaceMap.STEVE.eyes(), m.eyes());
        assertEquals(4, m.eyes().row());
        assertEquals(-1, m.hairLine());
        assertFalse(m.mouth().found());
        assertEquals(FaceMap.STEVE.mouth(), m.mouth());
        assertEquals(Faces.SKIN, m.skin());
    }

    @Test
    void aWrongSizedImageGivesTheFallbackToo() {
        assertEquals(FaceMap.STEVE, FaceMap.of(new int[10], NO_OVERLAY));
        assertEquals(FaceMap.STEVE, FaceMap.of(null, null));
    }

    @Test
    void aMissingOverlayIsNoOverlay() {
        assertEquals(map(Faces.STEVE), FaceMap.of(Faces.STEVE, null));
    }

    @Test
    void theSteveFallbackIsSteveFound() {
        FaceMap steve = map(Faces.STEVE);
        assertEquals(steve.eyes().row(), FaceMap.STEVE.eyes().row());
        assertEquals(steve.eyes().leftX(), FaceMap.STEVE.eyes().leftX());
        assertEquals(steve.eyes().leftIris(), FaceMap.STEVE.eyes().leftIris());
        assertEquals(steve.mouth().row(), FaceMap.STEVE.mouth().row());
        assertFalse(FaceMap.STEVE.eyes().found());
    }
}

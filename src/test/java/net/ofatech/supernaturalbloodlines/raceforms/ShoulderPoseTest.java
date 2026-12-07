package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import net.ofatech.supernaturalbloodlines.core.raceform.ShoulderPose;
import org.junit.jupiter.api.Test;

/** Where a creature's arm bone is put in the first person: its pivot on the player's shoulder, hanging down, at a size that fills the view like the player's arm. */
class ShoulderPoseTest {
    private static final float EPS = 1e-4f;

    @Test
    void anArmAboutAsLongAsThePlayersKeepsItsSize() {
        assertEquals(1f, ShoulderPose.scaleFor(12f), EPS);
        assertEquals(1f, ShoulderPose.scaleFor(13f), EPS, "the lizardman's arm");
        assertEquals(1f, ShoulderPose.scaleFor(ShoulderPose.KEEP_MIN), EPS);
        assertEquals(1f, ShoulderPose.scaleFor(ShoulderPose.KEEP_MAX), EPS);
    }

    @Test
    void aMuchLongerArmIsBroughtDownToTwelvePixels() {
        assertEquals(0.5f, ShoulderPose.scaleFor(24f), EPS);
        assertEquals(12f / 20f, ShoulderPose.scaleFor(20f), EPS);
    }

    @Test
    void aMuchShorterArmIsGrownToTwelvePixels() {
        assertEquals(1.5f, ShoulderPose.scaleFor(8f), EPS);
    }

    @Test
    void theSizeChangeIsClampedSoATinyOrHugeArmIsNotBlownUpOrLost() {
        assertEquals(ShoulderPose.MAX_SCALE, ShoulderPose.scaleFor(1f), EPS);
        assertEquals(ShoulderPose.MIN_SCALE, ShoulderPose.scaleFor(500f), EPS);
    }

    @Test
    void aLengthThatIsNotMeasurableChangesNothing() {
        assertEquals(1f, ShoulderPose.scaleFor(0f), EPS);
        assertEquals(1f, ShoulderPose.scaleFor(-3f), EPS);
        assertEquals(1f, ShoulderPose.scaleFor(Float.NaN), EPS);
        assertEquals(1f, ShoulderPose.scaleFor(Float.POSITIVE_INFINITY), EPS);
    }

    @Test
    void thePivotOfTheBoneLandsOnTheShoulder() {
        ShoulderPose pose = ShoulderPose.of(-6f, 24f, 0f, 13f);
        assertArrayEquals(new float[] {0f, 0f, 0f}, pose.map(-6f, 24f, 0f), EPS);
    }

    @Test
    void whatIsBelowThePivotHangsDownTheShoulderFrameAndIsScaledAboutIt() {
        ShoulderPose pose = ShoulderPose.of(6f, 24f, 0f, 24f);
        assertArrayEquals(new float[] {0f, 5.5f, 0f}, pose.map(6f, 13f, 0f), EPS, "11 px below the pivot is 5.5 px below the shoulder at half size");
    }

    @Test
    void theBakedFrameIsTurnedIntoThePlayerModelFrameLikeAVanillaEntityIs() {
        ShoulderPose pose = ShoulderPose.of(0f, 24f, 0f, 12f);
        assertArrayEquals(new float[] {-2f, 0f, 3f}, pose.map(2f, 24f, 3f), EPS, "x is flipped, z is kept, y goes down");
    }
}

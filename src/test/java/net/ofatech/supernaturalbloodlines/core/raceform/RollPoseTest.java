package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class RollPoseTest {
    private static Vector3f at(Matrix4f m, float x, float y, float z) {
        return m.transformPosition(new Vector3f(x, y, z));
    }

    private static void assertNear(Vector3f want, Vector3f got) {
        assertEquals(want.x, got.x, 1.0E-4F, "x of " + got);
        assertEquals(want.y, got.y, 1.0E-4F, "y of " + got);
        assertEquals(want.z, got.z, 1.0E-4F, "z of " + got);
    }

    @Test
    void aTorsoAtRestMovesNothing() {
        RollPose rest = new RollPose(0, 0, 0, 0, 0, 0);
        assertTrue(rest.atRest());
        assertNear(new Vector3f(0.3F, 1.0F, -0.2F), at(rest.fit(0.9F), 0.3F, 1.0F, -0.2F));
        assertFalse(new RollPose(0, 0.5F, 0, 0, 0, 0).atRest());
    }

    @Test
    void aSinkingTorsoLowersTheBodyByTheSameBlocks() {
        // the torso part moves down 8 pixels (y is down in model pixels): half a block
        Matrix4f m = new RollPose(0, 8, 0, 0, 0, 0).fit(0.9F);
        assertNear(new Vector3f(0, 0.9F - 0.5F, 0), at(m, 0, 0.9F, 0));
        assertNear(new Vector3f(1, 0.5F, 2), at(m, 1, 1.0F, 2));
    }

    @Test
    void aHalfTurnForwardPutsTheMiddleWhereThePlayersTorsoMiddleGoesAndTheBodyUpsideDown() {
        // torso turned half a turn about x: its middle (6 px under the pivot) ends 6 px above it, 0.75 block higher in the entity frame than 12 px below
        Matrix4f m = new RollPose(0, 0, 0, (float) Math.PI, 0, 0).fit(0.9F);
        assertNear(new Vector3f(0, 0.9F + 0.75F, 0), at(m, 0, 0.9F, 0));
        // the head end of the body (0.5 above its middle) is now 0.5 under it, the front (z) end swaps sides
        assertNear(new Vector3f(0, 0.9F + 0.75F - 0.5F, 0), at(m, 0, 1.4F, 0));
        assertNear(new Vector3f(0, 0.9F + 0.75F, -0.4F), at(m, 0, 0.9F, 0.4F));
    }

    @Test
    void theSameRollOfALargerBodyTurnsAboutItsOwnMiddle() {
        Matrix4f big = new RollPose(0, 0, 0, (float) Math.PI, 0, 0).fit(3.0F);
        assertNear(new Vector3f(0, 3.0F + 0.75F, 0), at(big, 0, 3.0F, 0));
        assertNear(new Vector3f(0, 3.0F + 0.75F - 2.0F, 0), at(big, 0, 5.0F, 0));
    }
}

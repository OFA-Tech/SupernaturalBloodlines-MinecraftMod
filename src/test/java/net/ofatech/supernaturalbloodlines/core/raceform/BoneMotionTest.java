package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.raceform.BoneMotion.Delta;
import net.ofatech.supernaturalbloodlines.core.raceform.BoneMotion.Inputs;
import org.junit.jupiter.api.Test;

/** What our own bodies do with the bone names the Blockbench models use. */
class BoneMotionTest {
    private static Inputs walking(float swing) {
        return new Inputs(swing, 1f, 20f, 0f, 0f, true);
    }

    @Test
    void aSlimeHopsWhileItWalksAndRestsStill() {
        assertEquals(0f, BoneMotion.of("hop", new Inputs(1.0f, 0f, 20f, 0f, 0f, true)).dy(), 1e-6);
        float up = BoneMotion.of("hop", walking(1.0f)).dy();
        assertTrue(up < 0f && up >= -3f, "a hop lifts the body, at most three sixteenths of a block: " + up);
    }

    @Test
    void theSquashBoneBreathesAtRestAndKeepsItsVolumeRoughlyWhileHopping() {
        float[] still = BoneMotion.scaleOf("squash", new Inputs(0f, 0f, 15.7f, 0f, 0f, true));
        assertTrue(Math.abs(still[1] - 1f) <= 0.031f && still[0] == still[2], "a breath is a few per cent");
        float[] air = BoneMotion.scaleOf("squash", new Inputs(1.7f, 1f, 0f, 0f, 0f, true));
        float[] land = BoneMotion.scaleOf("squash", new Inputs(0f, 1f, 0f, 0f, 0f, true));
        assertTrue(air[1] > 1f && air[0] < 1f, "stretched in the air");
        assertTrue(land[1] < 1f && land[0] > 1f, "squashed on landing");
        assertEquals(1f, BoneMotion.scaleOf("head", walking(1f))[1], 0f);
    }

    @Test
    void theHeadFollowsTheViewInRadians() {
        Delta d = BoneMotion.of("head", new Inputs(0, 0, 0, 90f, -45f, true));
        assertEquals((float) Math.PI / 2, d.ry(), 1e-4);
        assertEquals((float) -Math.PI / 4, d.rx(), 1e-4);
    }

    @Test
    void diagonalLegsSwingTogetherAndTheOtherPairOpposite() {
        Inputs in = walking(1.0f);
        Delta fl = BoneMotion.of("leg_fl", in);
        Delta br = BoneMotion.of("leg_br", in);
        Delta fr = BoneMotion.of("leg_fr", in);
        Delta bl = BoneMotion.of("leg_bl", in);
        assertEquals(fl.rx(), br.rx(), 1e-5);
        assertEquals(fr.rx(), bl.rx(), 1e-5);
        assertEquals(-fl.rx(), fr.rx(), 1e-5);
        assertTrue(Math.abs(fl.rx()) > 0.1f);
    }

    @Test
    void aStandingBodyHoldsItsLegsStill() {
        Inputs still = new Inputs(3f, 0f, 5f, 0f, 0f, true);
        assertEquals(0f, BoneMotion.of("leg_fl", still).rx(), 1e-6f);
        assertEquals(0f, BoneMotion.of("leg_l2", still).ry(), 1e-6f);
    }

    @Test
    void insectLegsAlternateAcrossTheBodyAndAlongIt() {
        Inputs in = walking(0.7f);
        float l1 = BoneMotion.of("leg_l1", in).ry();
        float l2 = BoneMotion.of("leg_l2", in).ry();
        float r1 = BoneMotion.of("leg_r1", in).ry();
        assertEquals(-l1, l2, 1e-5);
        assertEquals(-l1, r1, 1e-5);
    }

    @Test
    void wingsFlapInTheAirAndRestOnTheGroundMirrored() {
        Inputs air = new Inputs(0, 0, 3f, 0, 0, false);
        Inputs ground = new Inputs(0, 0, 3f, 0, 0, true);
        float l = BoneMotion.of("wing_l", air).rz();
        float r = BoneMotion.of("wing_r", air).rz();
        assertEquals(-l, r, 1e-5);
        assertTrue(Math.abs(BoneMotion.of("wing_front_l", air).rz()) > Math.abs(BoneMotion.of("wing_front_l", ground).rz()));
        assertTrue(Math.abs(BoneMotion.of("wing_l", ground).rz()) < 0.1f);
    }

    @Test
    void theHoverBobStaysSmallAndTheSpinTurns() {
        for (float age = 0; age < 200; age += 3) {
            assertTrue(Math.abs(BoneMotion.of("hover", new Inputs(0, 0, age, 0, 0, false)).dy()) <= 1.3f);
        }
        assertTrue(BoneMotion.of("spin_ring", new Inputs(0, 0, 100f, 0, 0, false)).ry() > BoneMotion.of("spin_ring", new Inputs(0, 0, 10f, 0, 0, false)).ry());
    }

    @Test
    void anUnknownBoneDoesNotMove() {
        assertEquals(new Delta(0, 0, 0, 0), BoneMotion.of("body", walking(2f)));
    }
}

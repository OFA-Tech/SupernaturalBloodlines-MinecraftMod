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
    void aBlockRaisesTheGuardingArmAcrossTheChestAndLeavesOtherBonesAlone() {
        Delta right = BoneMotion.guard("arm_r", true);
        assertEquals(-0.9424779f, right.rx(), 1e-6, "raised forward as the vanilla block pose");
        assertEquals(-0.5235988f, right.ry(), 1e-6, "turned in");
        assertTrue(BoneMotion.guard("arm_r_low", true).rx() > 0f, "the forearm bends as a raised arm's does");
        Delta left = BoneMotion.guard("arm_l", true);
        assertTrue(left.rx() < 0f && left.rx() > right.rx() && left.ry() == 0f, "the other arm only comes a little forward: " + left);
        assertEquals(0.5235988f, BoneMotion.guard("arm_l", false).ry(), 1e-6, "a left-hand block turns the left arm in, the other way");
        for (String other : new String[] {"head", "leg_l", "tail1", "arm_x", "wing_big_l"}) {
            assertEquals(new Delta(0, 0, 0, 0), BoneMotion.guard(other, true), other);
        }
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
    void theArmsSwingAgainstTheLegsAndTheRightArmSlamsOnTheAttack() {
        Inputs in = walking(1.0f);
        assertEquals(-BoneMotion.of("arm_l", in).rx(), BoneMotion.of("arm_r", in).rx(), 0.2f, "an arm swings opposite its partner");
        assertEquals(BoneMotion.of("leg_fl", in).rx() > 0, BoneMotion.of("arm_l", in).rx() < 0, "the left arm swings against the left leg");
        Inputs still = new Inputs(0, 0, 20f, 0f, 0f, true);
        float swung = BoneMotion.of("arm_r", still, 0.5f).rx();
        assertTrue(swung < -1.5f, "the main arm is raised forward on the strike: " + swung);
        assertTrue(BoneMotion.of("arm_l", still, 0.5f).rx() > swung, "the other arm goes half as far");
        assertTrue(BoneMotion.of("arm_r_low", still, 0.5f).rx() > 0.6f, "the forearm bends where the arm is raised");
        assertEquals(Delta.NONE.rx(), BoneMotion.of("arm_x", still).rx(), 0f, "an unknown arm stays");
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
    void aBirdPitchesForwardFoldsItsTalonsAndFansItsTailInTheAirOnly() {
        Inputs ground = walking(1f);
        Inputs air = new Inputs(1f, 1f, 20f, 0f, 0f, false);
        assertEquals(0f, BoneMotion.of("fly", ground).rx(), 0f);
        assertTrue(BoneMotion.of("fly", air).rx() > 0.2f, "nose down in the air");
        assertEquals(BoneMotion.of("leg_bl", ground).rx(), BoneMotion.of("talon_l", ground).rx(), 1e-6f, "on the ground a talon walks as a hind leg");
        assertTrue(BoneMotion.of("talon_r", air).rx() > 0.8f && BoneMotion.of("talon_r_low", air).rx() > 0.5f, "folded back in the air");
        float left = BoneMotion.of("tailfan1", air).ry() - BoneMotion.of("tailfan1", ground).ry();
        float right = BoneMotion.of("tailfan5", air).ry() - BoneMotion.of("tailfan5", ground).ry();
        assertTrue(left < 0f && right > 0f, "the outer plumes open out: " + left + " " + right);
        assertEquals(0f, BoneMotion.of("tailfan3", air).ry() - BoneMotion.of("tailfan3", ground).ry(), 1e-6f, "the middle one stays");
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

    @Test
    void theJawOpensOnTheAttackAndAHowlingBodyOpensItWithItsHead() {
        Inputs rest = new Inputs(0, 0, 100, 0, 0, true);
        assertEquals(0f, BoneMotion.of("howl_jaw", rest, 0f).rx(), 1e-6);
        assertTrue(BoneMotion.of("howl_jaw", rest, 0.5f).rx() > 0.6f, "the attack opens it");
        assertTrue(BoneMotion.of("jaw", rest, 0.5f).rx() > 0.6f);
        Inputs howling = new Inputs(0, 0, 45, 0, 0, true);
        assertTrue(BoneMotion.howl(howling) > 0.99f, "mid-howl at tick 45");
        assertTrue(BoneMotion.of("howl", howling).rx() < -0.7f, "the head is up");
        assertTrue(BoneMotion.of("howl_jaw", howling, 0f).rx() > 0.5f, "the mouth is open");
        assertEquals(0f, BoneMotion.of("jaw", howling, 0f).rx(), 1e-6, "a plain jaw does not howl");
        assertEquals(0f, BoneMotion.of("howl", new Inputs(0, 0.5f, 45, 0, 0, true)).rx(), 1e-6, "no howl while it walks");
        assertEquals(0f, BoneMotion.howl(new Inputs(0, 0, 300, 0, 0, true)), 1e-6, "and none between howls");
    }

    @Test
    void anEarFlicksNowAndThenAndTheLowerLegFollowsTheUpperOne() {
        assertEquals(0f, BoneMotion.of("ear_l", new Inputs(0, 0, 100, 0, 0, true)).rz(), 1e-6);
        Inputs flick = new Inputs(0, 0, 5, 0, 0, true);
        assertTrue(BoneMotion.of("ear_l", flick).rz() > 0.3f && BoneMotion.of("ear_r", new Inputs(0, 0, 5 + 170 - 37, 0, 0, true)).rz() < -0.3f);
        for (float swing = 0; swing < 7; swing += 0.5f) {
            Inputs walk = new Inputs(swing, 1f, 10, 0, 0, true);
            float upper = BoneMotion.of("leg_fl", walk).rx();
            assertEquals(0.8f * Math.max(0f, -upper), BoneMotion.of("leg_fl_low", walk).rx(), 1e-5);
            assertTrue(BoneMotion.of("leg_bl_low", walk).rx() >= 0f, "a lower leg never bends the wrong way");
        }
        assertEquals(0f, BoneMotion.of("leg_fl_low", new Inputs(0, 0, 3, 0, 0, true)).rx(), 1e-6, "standing");
    }
}
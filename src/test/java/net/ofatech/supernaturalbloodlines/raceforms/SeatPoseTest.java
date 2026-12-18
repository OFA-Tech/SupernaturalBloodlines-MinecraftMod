package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import net.ofatech.supernaturalbloodlines.core.raceform.SeatPose;
import org.junit.jupiter.api.Test;

class SeatPoseTest {
    /** Tensura's lizardman, bone for bone (geo/entity/lizardman.geo.json in the 2.0.1.5 jar). */
    private static Map<String, String> lizardman() {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("All", null);
        p.put("body", "All");
        p.put("head", "body");
        p.put("rightArm", "body");
        p.put("MiscRA", "rightArm");
        p.put("rightItem", "MiscRA");
        p.put("rightArmArmor", "MiscRA");
        p.put("leftArm", "body");
        p.put("MiscLA", "leftArm");
        p.put("leftItem", "MiscLA");
        p.put("leftArmArmor", "MiscLA");
        p.put("leftLeg", "body");
        p.put("leftLegArmor", "leftLeg");
        p.put("leftBootArmor", "leftLeg");
        p.put("rightLeg", "body");
        p.put("rightLegArmor", "rightLeg");
        p.put("rightBootArmor", "rightLeg");
        p.put("Tail", "body");
        return p;
    }

    @Test
    void aTwoLeggedCreatureBendsBothTopLegsForwardAndRaisesItsArms() {
        SeatPose.Bones b = SeatPose.of(lizardman());
        assertEquals(java.util.Set.of("leftLeg", "rightLeg"), b.legs());
        assertEquals("leftArm", b.leftArm());
        assertEquals("rightArm", b.rightArm());
        // GeckoLib's x rotation is Bedrock's negated: forward is positive, as the lizardman's own sit clip (-90 in its file) is
        assertTrue(SeatPose.LEG > 1.3f && SeatPose.LEG < 1.6f, "a seated leg is near level: " + SeatPose.LEG);
        assertTrue(SeatPose.ARM > 0f && SeatPose.ARM < SeatPose.LEG);
    }

    @Test
    void anUprightBodySitsItsFeetUnderTheSeatAsVanillasPlayerDoes() {
        // vanilla: Player.DEFAULT_VEHICLE_ATTACHMENT is (0, 0.6, 0) for its 1.8 tall box
        assertEquals(0.6f, SeatPose.vehicleAttachment(0.6f, 1.8f), 1e-5);
        assertEquals(0.65f, SeatPose.vehicleAttachment(0.6f, 1.95f), 1e-5, "the owner's Lizardman box");
        assertEquals(0f, SeatPose.vehicleAttachment(1.3f, 0.85f), "a wolf lies on the seat");
        assertEquals(0f, SeatPose.vehicleAttachment(0.5f, 0.5f), "a slime sits on the seat");
    }

    /** BoatModel.animatePaddle (1.21.1, javap): yRot = clampedLerp(-pi/4, pi/4, (sin(1 - f) + 1) / 2). */
    private static float vanillaOarYaw(float f) {
        float t = ((float) Math.sin(1f - f) + 1f) / 2f;
        return (float) (-Math.PI / 4 + Math.PI / 2 * Math.max(0f, Math.min(1f, t)));
    }

    @Test
    void theArmFollowsItsOarThroughTheStroke() {
        float lastYaw = Float.NaN, lastArm = Float.NaN;
        for (float f = 0f; f < 2f * (float) Math.PI; f += (float) Math.PI / 8f) {
            float arm = SeatPose.rowArm(f);
            assertTrue(arm >= SeatPose.ROW_IN - 1e-5f && arm <= SeatPose.ROW_OUT + 1e-5f, "arm out of range at " + f + ": " + arm);
            float yaw = vanillaOarYaw(f);
            if (!Float.isNaN(lastYaw) && Math.abs(yaw - lastYaw) > 1e-4f) {
                // the oar turns about its rowlock: its blade sweeps one way, its handle (and the hand on it) the other, every step
                assertEquals(-Math.signum(yaw - lastYaw), Math.signum(arm - lastArm), "arm and handle part at " + f);
            }
            lastYaw = yaw;
            lastArm = arm;
        }
        assertEquals(SeatPose.ROW_IN, SeatPose.rowArm(1f - (float) Math.PI / 2f), 1e-5, "blade swept fully forward: handle at the chest, arm in");
        assertEquals(SeatPose.ROW_OUT, SeatPose.rowArm(1f + (float) Math.PI / 2f), 1e-5, "blade back: handle forward, arm out");
    }

    @Test
    void armorAndLowerLegBonesAreNotBent() {
        Map<String, String> p = lizardman();
        p.put("leftLegLower", "leftLeg");
        SeatPose.Bones b = SeatPose.of(p);
        assertEquals(java.util.Set.of("leftLeg", "rightLeg"), b.legs());
    }

    @Test
    void ourTwoLeggedBodySitsAsARiderAndOurFourLeggedBodyLiesDown() {
        // forward is negative on our vanilla-part bodies (BoneMotion.guard raises an arm forward by a negative turn)
        assertEquals(-SeatPose.LEG, SeatPose.ours("leg_fl", false).rx());
        assertEquals(-SeatPose.ARM, SeatPose.ours("arm_r", false).rx());
        assertTrue(SeatPose.ours("leg_fl", true).rx() < 0 && SeatPose.ours("leg_bl", true).rx() > 0, "a lying body's forelegs go forward, hind legs back");
        assertEquals(0f, SeatPose.ours("tail1", true).rx());
        assertEquals(0f, SeatPose.ours("leg_l1", true).rx(), "an insect's legs are not folded");
    }

    @Test
    void aLyingBodySinksByItsHipLessTheFoldedLeg() {
        var v = new net.ofatech.supernaturalbloodlines.core.raceform.Geometry.Vec(0, 0, 0);
        // root at the feet (24 in model space, y down), body 10 up, hind leg hanging from 0 under the body: its hip is 10 over the feet
        var hind = new net.ofatech.supernaturalbloodlines.core.raceform.Geometry.Bone("leg_bl", v, v, java.util.List.of(), java.util.List.of());
        var body = new net.ofatech.supernaturalbloodlines.core.raceform.Geometry.Bone("body", new net.ofatech.supernaturalbloodlines.core.raceform.Geometry.Vec(0, -10, 0), v,
                java.util.List.of(), java.util.List.of(hind));
        var root = new net.ofatech.supernaturalbloodlines.core.raceform.Geometry.Bone("root", new net.ofatech.supernaturalbloodlines.core.raceform.Geometry.Vec(0, 24, 0), v,
                java.util.List.of(), java.util.List.of(body));
        assertEquals(8f, SeatPose.sink(java.util.List.of(root)), 1e-4);
        assertEquals(0f, SeatPose.sink(java.util.List.of(new net.ofatech.supernaturalbloodlines.core.raceform.Geometry.Bone("root", v, v, java.util.List.of(), java.util.List.of()))));
    }

    @Test
    void aFourLeggedOrLeglessCreatureBendsNoLegs() {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("body", null);
        for (String leg : new String[] {"leg_fl", "leg_fr", "leg_bl", "leg_br"}) {
            p.put(leg, "body");
        }
        assertTrue(SeatPose.of(p).legs().isEmpty(), "a quadruped is not seated as a biped");
        Map<String, String> slime = new LinkedHashMap<>();
        slime.put("cube", null);
        assertTrue(SeatPose.of(slime).legs().isEmpty());
    }
}

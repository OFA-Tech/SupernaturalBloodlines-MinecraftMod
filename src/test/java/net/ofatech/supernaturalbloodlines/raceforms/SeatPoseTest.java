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
        assertEquals(java.util.Set.of("leftArm", "rightArm"), b.arms());
        // GeckoLib's x rotation is Bedrock's negated: forward is positive, as the lizardman's own sit clip (-90 in its file) is
        assertTrue(SeatPose.LEG > 1.3f && SeatPose.LEG < 1.6f, "a seated leg is near level: " + SeatPose.LEG);
        assertTrue(SeatPose.ARM > 0f && SeatPose.ARM < SeatPose.LEG);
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

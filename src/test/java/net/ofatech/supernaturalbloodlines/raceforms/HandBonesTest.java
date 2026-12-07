package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.raceform.ArmBox;
import net.ofatech.supernaturalbloodlines.core.raceform.HandBones;
import net.ofatech.supernaturalbloodlines.core.raceform.HandBones.Kind;
import org.junit.jupiter.api.Test;

/** Which bone of a GeckoLib creature is its hand, and where a ring sits on an arm box; the bones themselves need a client. */
class HandBonesTest {
    /** The bones of Tensura's lizardman (assets/tensura/geo/entity/lizardman.geo.json), in file order. */
    private static final List<String> LIZARDMAN = List.of("All", "body", "head", "leftHorn", "rightHorn", "headArmor", "hair", "bodyArmor", "wings", "rightWing", "leftWing",
            "rightArm", "MiscRA", "rightItem", "rightArmArmor", "leftArm", "MiscLA", "leftItem", "leftArmArmor", "leftLeg", "rightLeg", "Tail");

    @Test
    void theLizardmansHandIsItsItemBoneNotTheEmptyArmBoneAboveTheSwingingOne() {
        assertEquals(new HandBones.Pick("rightItem", Kind.ITEM), HandBones.pick(LIZARDMAN, false).orElseThrow());
        assertEquals(new HandBones.Pick("leftItem", Kind.ITEM), HandBones.pick(LIZARDMAN, true).orElseThrow());
    }

    @Test
    void anItemBeatsAHandBeatsAnArm() {
        assertEquals(Kind.ITEM, HandBones.pick(List.of("right_arm", "right_hand", "right_item"), false).orElseThrow().kind());
        assertEquals("right_hand", HandBones.pick(List.of("right_arm", "right_hand"), false).orElseThrow().name());
        assertEquals("right_arm", HandBones.pick(List.of("body", "right_arm"), false).orElseThrow().name());
    }

    @Test
    void casingSeparatorsAndWordOrderDoNotMatter() {
        assertEquals("arm_right", HandBones.pick(List.of("arm_right"), false).orElseThrow().name());
        assertEquals("RightArm", HandBones.pick(List.of("RightArm"), false).orElseThrow().name());
        assertEquals("hand-left", HandBones.pick(List.of("hand-left"), true).orElseThrow().name());
        assertEquals("LeftHand", HandBones.pick(List.of("LeftHand"), true).orElseThrow().name());
        assertEquals("rArm", HandBones.pick(List.of("rArm"), false).orElseThrow().name());
    }

    @Test
    void aHandIsOnlyAsideItSelf() {
        assertTrue(HandBones.pick(List.of("leftArm", "leftHand"), false).isEmpty(), "no right hand on a model of left parts");
        assertTrue(HandBones.pick(List.of("rightArmArmor", "MiscRA", "rightWing", "rightLeg"), false).isEmpty(), "armor, wings, legs and unknown names are no hand");
        assertTrue(HandBones.pick(List.of(), true).isEmpty());
    }

    @Test
    void theFirstOfTwoEqualBonesWins() {
        assertEquals("rightArm", HandBones.pick(List.of("rightArm", "right_arm"), false).orElseThrow().name());
    }

    @Test
    void anArmBoxKnowsItsWidthDepthCentreAndLowEnd() {
        ArmBox classic = new ArmBox(-3, 1, -2, 10, -2, 2, true);
        assertEquals(4f, classic.width());
        assertEquals(4f, classic.depth());
        assertEquals(-1f, classic.cx());
        assertEquals(0f, classic.cz());
        assertEquals(8.75f, classic.anchorY(), "the y-down arm of the player: the ring is 1.25 px from the hand end (RingPose.Y)");
        ArmBox up = new ArmBox(4, 8, 13, 26, -2, 2, false);
        assertEquals(14.25f, up.anchorY(), "a y-up bone: 1.25 px from the lowest end");
        assertEquals(0.5f, new ArmBox(0, 1, 0, 1, 0, 1, true).anchorY(), "a stub shorter than 2.5 px: the middle of it");
    }

    @Test
    void theUnionOfCubesIsTheBoxOfAllOfThem() {
        ArmBox u = new ArmBox(-8, -4, 13, 26, -2, 2, false).union(new ArmBox(-7, -4, 12, 20, -2, 2, false));
        assertEquals(new ArmBox(-8, -4, 12, 26, -2, 2, false), u);
        assertEquals(new ArmBox(1, 2, 3, 4, 5, 6, true), new ArmBox(1, 2, 3, 4, 5, 6, true).union(null), "nothing to add");
    }
}

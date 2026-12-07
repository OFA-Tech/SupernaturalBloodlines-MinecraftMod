package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.raceform.ArmChain;
import org.junit.jupiter.api.Test;

/** Which bones are drawn as a GeckoLib creature's first-person arm; the trees are the arm parts of Tensura's geo files (name:parent, parent empty for a top bone). */
class ArmChainTest {
    private static Map<String, String> tree(String... pairs) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String pair : pairs) {
            String[] p = pair.split(":", -1);
            out.put(p[0], p[1].isEmpty() ? null : p[1]);
        }
        return out;
    }

    private static final Map<String, String> LIZARDMAN = tree("All:", "body:All", "head:body", "rightArm:body", "MiscRA:rightArm", "rightItem:MiscRA", "rightArmArmor:MiscRA",
            "leftArm:body", "MiscLA:leftArm", "leftItem:MiscLA", "leftArmArmor:MiscLA", "leftLeg:body", "rightLeg:body", "Tail:body");
    private static final Map<String, String> ORC = tree("Chest:", "RightArm:Chest", "MiscRightArm:RightArm", "RightArmLower:MiscRightArm", "RightHand:RightArmLower",
            "RightArmArmor:MiscRightArm", "LeftArm:Chest", "MiscLeftArm:LeftArm", "LeftArmLower:MiscLeftArm", "LeftHand:LeftArmLower", "LeftArmArmor:MiscLeftArm");
    private static final Map<String, String> WAR_GNOME = tree("MiscUpper:", "RightArm:MiscUpper", "MiscRA:RightArm", "RightForearm:MiscRA", "MiscRF:RightForearm",
            "RightHand:MiscRF", "MiscRH:RightHand", "Shield:MiscRH", "LeftArm:MiscUpper", "MiscLA:LeftArm", "LeftForearm:MiscLA", "Cloth:MiscLA", "LeftHand:LeftForearm",
            "Sword:LeftHand");
    private static final Map<String, String> DIREWOLF = tree("body:", "head:body", "frontLeftLeg:body", "frontRightLeg:body", "tail:body");

    private static ArmChain.Chain pick(Map<String, String> tree, boolean left) {
        return ArmChain.select(tree, left).orElseThrow();
    }

    @Test
    void theLizardmansArmIsItsArmBoneAndEverythingUnderItButTheArmor() {
        ArmChain.Chain right = pick(LIZARDMAN, false);
        assertEquals("rightArm", right.root());
        assertEquals(Set.of("rightArm", "MiscRA", "rightItem"), right.bones());
        assertEquals(Set.of("leftArm", "MiscLA", "leftItem"), pick(LIZARDMAN, true).bones());
    }

    @Test
    void theRootIsTheHighestArmBoneAboveTheHandNotALowerArmOrAMiscBone() {
        ArmChain.Chain orc = pick(ORC, false);
        assertEquals("RightArm", orc.root());
        assertEquals(Set.of("RightArm", "MiscRightArm", "RightArmLower", "RightHand"), orc.bones());
        assertEquals("LeftArm", pick(WAR_GNOME, true).root());
    }

    @Test
    void aShieldSwordClothOrArmorBoneIsNotTheArm() {
        assertEquals(Set.of("RightArm", "MiscRA", "RightForearm", "MiscRF", "RightHand", "MiscRH"), pick(WAR_GNOME, false).bones());
        assertEquals(Set.of("LeftArm", "MiscLA", "LeftForearm", "LeftHand"), pick(WAR_GNOME, true).bones());
        assertFalse(pick(ORC, false).bones().contains("RightArmArmor"));
        assertFalse(pick(ORC, true).bones().contains("LeftArmArmor"));
    }

    @Test
    void theOtherArmAndTheBodyAreNeverInTheChain() {
        Set<String> right = pick(ORC, false).bones();
        assertFalse(right.contains("LeftArm"));
        assertFalse(right.contains("Chest"));
        assertFalse(pick(LIZARDMAN, false).bones().contains("body"));
    }

    @Test
    void aModelWithoutAnArmBoneHasNoChain() {
        assertEquals(Optional.empty(), ArmChain.select(DIREWOLF, false));
        assertEquals(Optional.empty(), ArmChain.select(DIREWOLF, true));
        assertEquals(Optional.empty(), ArmChain.select(Map.of(), false));
    }

    @Test
    void aHandWithNoArmBoneAboveItHasNoChainSoTheColouredArmIsKept() {
        assertEquals(Optional.empty(), ArmChain.select(tree("body:", "Right.Hand:body"), false));
    }

    @Test
    void theArmsOfOneSideOnlyAreNeverTakenForTheOtherSide() {
        assertEquals(Optional.empty(), ArmChain.select(tree("body:", "leftArm:body", "MiscLA:leftArm"), false));
    }

    @Test
    void aTreeThatLoopsOnItselfDoesNotHangTheClient() {
        Map<String, String> loop = tree("rightArm:rightItem", "rightItem:rightArm");
        assertEquals(Optional.empty(), ArmChain.select(loop, false));
    }
}

package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.raceform.ArmBoneFlags;
import org.junit.jupiter.api.Test;

/** GeckoLib's setHidden(true) also hides the bone's children, so a body bone above the arm must be hidden without hiding the arm under it. */
class ArmBoneFlagsTest {
    @Test
    void aBoneOutsideTheArmIsHiddenButItsChildrenStillDrawBecauseTheArmHangsUnderIt() {
        ArmBoneFlags.Flags body = ArmBoneFlags.forArm(new ArmBoneFlags.Flags(false, false), false);
        assertTrue(body.hidden());
        assertFalse(body.childrenHidden());
    }

    @Test
    void aBoneOutsideTheArmThatHidItsChildrenAlreadyStillHasThemDrawn() {
        assertFalse(ArmBoneFlags.forArm(new ArmBoneFlags.Flags(false, true), false).childrenHidden());
    }

    @Test
    void anArmBoneIsDrawnAndKeepsWhatTheCreatureDecidedForItsChildren() {
        assertEquals(new ArmBoneFlags.Flags(false, false), ArmBoneFlags.forArm(new ArmBoneFlags.Flags(true, false), true));
        assertEquals(new ArmBoneFlags.Flags(false, true), ArmBoneFlags.forArm(new ArmBoneFlags.Flags(false, true), true));
    }
}

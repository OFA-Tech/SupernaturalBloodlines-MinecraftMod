package net.ofatech.supernaturalbloodlines.compat.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.entity.HumanoidArm;
import org.junit.jupiter.api.Test;

/** Infinity's placement on a body of ours is the one Infinity puts on the player, and the arm it goes on is the player's. */
class GauntletAnchorsTest {
    @Test
    void theRightArmGetsTheHalfTurnAndTheLeftTheQuarter() {
        assertEquals(GauntletAnchors.RIGHT_DEGREES, GauntletAnchors.worn(false).turnDegrees(), "the right hand turns a half");
        assertEquals(GauntletAnchors.LEFT_DEGREES, GauntletAnchors.worn(true).turnDegrees(), "the left hand turns a quarter");
    }

    @Test
    void thePlacementIsInfinitesOwnOnTheArmPart() {
        GauntletAnchors.Placement right = GauntletAnchors.worn(false);
        // read off GauntletLayer.render: the offset to the wrist, the turn, the scale, the put-back
        assertEquals(GauntletAnchors.SIDE, right.side());
        assertEquals(GauntletAnchors.DOWN, right.down());
        assertEquals(GauntletAnchors.FORWARD, right.forward());
        assertEquals(GauntletAnchors.SCALE_X, right.scaleX());
        assertEquals(GauntletAnchors.SCALE_Y, right.scaleY());
        assertEquals(GauntletAnchors.SCALE_Z, right.scaleZ());
        assertEquals(GauntletAnchors.SETTLE_X, right.settleX());
        assertEquals(GauntletAnchors.SETTLE_Y, right.settleY());
        assertEquals(GauntletAnchors.SETTLE_Z, right.settleZ());
    }

    @Test
    void bothArmsGetTheSamePlacementApartFromTheTurn() {
        GauntletAnchors.Placement left = GauntletAnchors.worn(true);
        GauntletAnchors.Placement right = GauntletAnchors.worn(false);
        assertEquals(right.side(), left.side());
        assertEquals(right.down(), left.down());
        assertEquals(right.scaleX(), left.scaleX());
        assertEquals(right.scaleY(), left.scaleY());
        assertEquals(right.scaleZ(), left.scaleZ());
        assertEquals(right.settleX(), left.settleX());
        assertEquals(right.settleY(), left.settleY());
        assertEquals(right.settleZ(), left.settleZ());
    }

    @Test
    void theGauntletGoesOnTheHandItIsHeldIn() {
        // a right-handed player holding the gauntlet in the main hand wears it on the right arm
        assertEquals(HumanoidArm.RIGHT, GauntletAnchors.armOf(HumanoidArm.RIGHT, true));
        // held in the off hand, it goes on the other arm
        assertEquals(HumanoidArm.LEFT, GauntletAnchors.armOf(HumanoidArm.RIGHT, false));
        // a left-handed player is the mirror
        assertEquals(HumanoidArm.LEFT, GauntletAnchors.armOf(HumanoidArm.LEFT, true));
        assertEquals(HumanoidArm.RIGHT, GauntletAnchors.armOf(HumanoidArm.LEFT, false));
    }
}
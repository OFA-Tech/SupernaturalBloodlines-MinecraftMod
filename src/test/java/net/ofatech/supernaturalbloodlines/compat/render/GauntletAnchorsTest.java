package net.ofatech.supernaturalbloodlines.compat.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.entity.HumanoidArm;
import org.junit.jupiter.api.Test;

/** Infinity's placement on a body of ours is the one Infinity puts on the player, and the arm it goes on is the player's. */
class GauntletAnchorsTest {
    @Test
    void theRightArmGetsTheHalfTurnAndTheLeftTheQuarter() {
        // GauntletLayer.render (Infinity 1.3.4, javap): rotationDegrees(left ? 90F : 180F)
        assertEquals(180.0F, GauntletAnchors.worn(false).turnDegrees(), "the right hand turns a half");
        assertEquals(90.0F, GauntletAnchors.worn(true).turnDegrees(), "the left hand turns a quarter");
    }

    @Test
    void thePlacementIsInfinitesOwnOnTheArmPart() {
        GauntletAnchors.Placement right = GauntletAnchors.worn(false);
        // the literals of GauntletLayer.render in Infinity 1.3.4 (javap): translate((left ? 1 : -1) / 16F, 0.8625F, 0F), scale(0.55F, 0.44F, 1.05F),
        // translate(-0.5F, -1.08125F, -0.5078125F)
        assertEquals(-0.0625F, right.side());
        assertEquals(0.8625F, right.down());
        assertEquals(0.0F, right.forward());
        assertEquals(0.55F, right.scaleX());
        assertEquals(0.44F, right.scaleY());
        assertEquals(1.05F, right.scaleZ());
        assertEquals(-0.5F, right.settleX());
        assertEquals(-1.08125F, right.settleY());
        assertEquals(-0.5078125F, right.settleZ());
    }

    @Test
    void theSideIsOutwardOnEitherArm() {
        // GauntletLayer.render: translate((left ? 1 : -1) / 16F, 0.8625F, 0)
        assertEquals(0.0625F, GauntletAnchors.worn(true).side());
        assertEquals(-0.0625F, GauntletAnchors.worn(false).side());
    }

    @Test
    void aGeckoLibArmIsFittedToThePlayersArmFrame() {
        // a player-sized arm, 4 px wide: scale 1, the hand end of the arm frame (10 px below the pivot, 1 px outward) on the hand end of the box
        GauntletAnchors.GeoFrame right = GauntletAnchors.geoHand(-5F, 12F, 0F, 4F, false);
        assertEquals(-5F / 16F, right.x(), 1e-6);
        assertEquals(12F / 16F, right.y(), 1e-6);
        assertEquals(1F, right.scale(), 1e-6);
        assertEquals(1F / 16F, right.shoulderX(), 1e-6);
        assertEquals(-10F / 16F, right.shoulderY(), 1e-6);
        assertEquals(-1F / 16F, GauntletAnchors.geoHand(5F, 12F, 0F, 4F, true).shoulderX(), 1e-6);
        assertEquals(2F, GauntletAnchors.geoHand(0F, 0F, 0F, 8F, false).scale(), 1e-6, "an arm twice as wide wears it twice as big");
        assertEquals(0.5F, GauntletAnchors.geoHand(0F, 0F, 0F, 0.5F, false).scale(), 1e-6, "a claw still shows it");
        assertEquals(4F, GauntletAnchors.geoHand(0F, 0F, 0F, 40F, false).scale(), 1e-6, "a giant's fist is capped");
    }

    @Test
    void bothArmsGetTheSamePlacementApartFromTheTurnAndSide() {
        GauntletAnchors.Placement left = GauntletAnchors.worn(true);
        GauntletAnchors.Placement right = GauntletAnchors.worn(false);
        assertEquals(right.side(), -left.side());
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
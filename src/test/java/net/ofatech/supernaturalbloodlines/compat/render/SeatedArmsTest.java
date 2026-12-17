package net.ofatech.supernaturalbloodlines.compat.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.entity.HumanoidArm;
import org.junit.jupiter.api.Test;

/** The seated arms a body of ours poses from: which arm reaches, how far, and what the body does with them. */
class SeatedArmsTest {
    @Test
    void idleArmsHoldTheGripAndTheBodySitsUp() {
        SeatedArms idle = SeatedArms.idle(HumanoidArm.RIGHT, false);
        assertFalse(idle.rowing(), "nothing is pulled at idle");
        assertEquals(BoatSeating.GRIP_DEGREES, idle.armDegrees(false), 0.0001F, "the right arm holds the grip");
        assertEquals(BoatSeating.GRIP_DEGREES, idle.armDegrees(true), 0.0001F, "the left arm holds the grip");
        assertEquals(0.0F, idle.bodyDegrees(), 0.0001F, "the body sits up");
    }

    @Test
    void thePullingArmReachesAndTheOtherHoldsTheGrip() {
        // the right paddle is pulled: the right arm reaches, the left holds the grip
        SeatedArms arms = new SeatedArms(HumanoidArm.RIGHT, 0.0F, BoatSeating.FULL_PULL, false);
        assertTrue(arms.rowing());
        assertEquals(BoatSeating.REACH_DEGREES, arms.armDegrees(false), 0.0001F, "the pulling right arm reaches furthest");
        assertEquals(BoatSeating.GRIP_DEGREES, arms.armDegrees(true), 0.0001F, "the idle left arm holds the grip");
    }

    @Test
    void theOtherArmReachesWhenTheLeftPaddleIsPulled() {
        SeatedArms arms = new SeatedArms(HumanoidArm.LEFT, BoatSeating.FULL_PULL, 0.0F, false);
        assertTrue(arms.rowing());
        assertEquals(BoatSeating.REACH_DEGREES, arms.armDegrees(true), 0.0001F, "the pulling left arm reaches furthest");
        assertEquals(BoatSeating.GRIP_DEGREES, arms.armDegrees(false), 0.0001F, "the idle right arm holds the grip");
    }

    @Test
    void theBodyLeansOnTheHarderOfTwoPaddles() {
        // both pulled, the right harder: the lean is the right's
        SeatedArms arms = new SeatedArms(HumanoidArm.RIGHT, 0.2F, BoatSeating.FULL_PULL, false);
        assertEquals(BoatSeating.bodyDegrees(BoatSeating.FULL_PULL), arms.bodyDegrees(), 0.0001F, "the harder paddle sets the lean");
    }

    @Test
    void aLeftHandedRiderPullsTheFarPaddleWithTheMainHand() {
        // a left-handed rider's main hand is the right hand, on the far paddle; pulling it leans the same way
        SeatedArms arms = new SeatedArms(HumanoidArm.RIGHT, 0.0F, BoatSeating.FULL_PULL, true);
        assertEquals(BoatSeating.REACH_DEGREES, arms.armDegrees(false), 0.0001F, "the main hand still reaches on its paddle");
        assertEquals(BoatSeating.bodyDegrees(BoatSeating.FULL_PULL), arms.bodyDegrees(), 0.0001F);
    }
}
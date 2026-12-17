package net.ofatech.supernaturalbloodlines.compat.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The rules the seated pose and the gauntlet placement are built from. Pure: no client, no boat, no render. */
class BoatSeatingTest {
    @Test
    void aRightHandedRiderRowsTheNearPaddleWithTheMainHand() {
        // the main hand is on the near paddle; for a right-handed rider the near paddle is the left one
        assertTrue(BoatSeating.mainHandIsLeftPaddle(false), "a right-handed rider's main hand is on the left (near) paddle");
    }

    @Test
    void aLeftHandedRiderRowsTheOtherPaddleWithTheMainHand() {
        assertFalse(BoatSeating.mainHandIsLeftPaddle(true), "a left-handed rider's main hand is on the right (far) paddle");
    }

    @Test
    void aPullIsClampedToAFullStroke() {
        assertEquals(0.0F, BoatSeating.clamp(-1.0F), "a negative pull is idle");
        assertEquals(0.0F, BoatSeating.clamp(0.0F));
        assertEquals(0.5F, BoatSeating.clamp(0.5F));
        assertEquals(BoatSeating.FULL_PULL, BoatSeating.clamp(1.0F));
        assertEquals(BoatSeating.FULL_PULL, BoatSeating.clamp(99.0F), "a pull past a full stroke is spent, not more");
    }

    @Test
    void aPaddleReturnsToRestWithTheFrameRatherThanSnapping() {
        // the paddle was pulled last frame and is at rest now: the arm is part way back, not all the way
        float after = BoatSeating.blend(1.0F, 0.0F, 0.5F);
        assertTrue(after > 0.0F && after < 1.0F, "a half frame back from a full pull is part way, not snapped: " + after);
        assertEquals(1.0F, BoatSeating.blend(1.0F, 1.0F, 0.5F), "a held paddle stays held");
        assertEquals(0.0F, BoatSeating.blend(0.0F, 0.0F, 0.5F), "an idle paddle stays idle");
    }

    @Test
    void theArmsHoldTheGripAtIdleAndReachOnAFullPull() {
        assertEquals(BoatSeating.GRIP_DEGREES, BoatSeating.armDegrees(0.0F), 0.0001F, "idle holds the grip, not standing to attention");
        assertEquals(BoatSeating.REACH_DEGREES, BoatSeating.armDegrees(BoatSeating.FULL_PULL), 0.0001F, "a full pull reaches furthest");
        assertTrue(BoatSeating.armDegrees(0.5F) > BoatSeating.GRIP_DEGREES, "a pull reaches further than the grip");
        assertTrue(BoatSeating.armDegrees(0.5F) < BoatSeating.REACH_DEGREES, "a half pull is not a full reach");
    }

    @Test
    void theBodyLeansBackAsThePullLandsAndSitsUpAtIdle() {
        assertEquals(0.0F, BoatSeating.bodyDegrees(0.0F), 0.0001F, "idle sits up");
        assertEquals(-BoatSeating.LEAN_DEGREES, BoatSeating.bodyDegrees(BoatSeating.FULL_PULL), 0.0001F, "a full pull leans back");
        assertTrue(BoatSeating.bodyDegrees(0.5F) < 0.0F, "a pull leans back at all");
        assertTrue(BoatSeating.bodyDegrees(0.5F) > -BoatSeating.LEAN_DEGREES, "a half pull leans less than a full one");
    }
}
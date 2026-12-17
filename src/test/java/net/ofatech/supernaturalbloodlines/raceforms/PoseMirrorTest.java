package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.PoseMirror;
import org.junit.jupiter.api.Test;

/** The list of what the hidden creature copy takes from its player, as the design (section 6) writes it: the copy and the draw cannot be tested without a client, this can. */
class PoseMirrorTest {
    @Test
    void copiesExactlyTheDocumentedFields() {
        assertEquals(List.of("position", "yRot", "yBodyRot", "yHeadRot", "xRot", "pose", "sneaking", "sprinting", "swimming", "onGround",
                "walkAnimationPosition", "walkAnimationSpeed", "swingTime", "hurtTime", "deathTime", "tickCount",
                "deltaMovement", "inWater", "fallFlying", "vehicle"), PoseMirror.FIELDS);
    }

    /** GeoEntityRenderer (4.9.6): isMoving = (|dx| + |dz|) / 2 >= getMotionAnimThreshold (0.015) && walkAnimation.speed(partial) != 0. */
    private static boolean geckoLibMoving(PoseMirror.Motion m, float limbSwingAmount) {
        return (Math.abs(m.x()) + Math.abs(m.z())) / 2 >= 0.015 && limbSwingAmount != 0;
    }

    private static boolean geckoLibMoving(PoseMirror.Motion m) {
        return geckoLibMoving(m, 0.6f);
    }

    @Test
    void geckoLibNeedsTheWalkAnimationAsWellAsTheMotion() {
        PoseMirror.Motion walk = PoseMirror.Motion.between(10.215, 64, 5, 10.0, 64, 5);
        assertFalse(geckoLibMoving(walk, 0f), "a copy with motion but a frozen walk animation stands still");
        assertTrue(geckoLibMoving(walk, 0.6f));
    }

    @Test
    void aWalkingPlayerYieldsAMovingCopy() {
        PoseMirror.Motion walk = PoseMirror.Motion.between(10.215, 64, 5, 10.0, 64, 5);
        assertTrue(geckoLibMoving(walk));
        assertEquals(0.215, walk.x(), 1e-9);
    }

    @Test
    void aStandingPlayerYieldsAStillCopy() {
        PoseMirror.Motion still = PoseMirror.Motion.between(10, 64, 5, 10, 64, 5);
        assertFalse(geckoLibMoving(still));
        assertEquals(0, still.y());
    }

    @Test
    void aJumpRisesAndAFallSinks() {
        assertTrue(PoseMirror.Motion.between(0, 64.42, 0, 0, 64, 0).y() > 0);
        assertTrue(PoseMirror.Motion.between(0, 60.5, 0, 0, 61.2, 0).y() < 0);
    }

    @Test
    void theMotionComesFromThePositionNotFromTheDeltaTheClientNeverReceives() {
        // another player's delta movement is 0 on this client (players are not tracked for motion): only the positions say they walk
        assertTrue(geckoLibMoving(PoseMirror.Motion.between(3.3, 70, -8, 3.1, 70, -8)));
    }

    @Test
    void noFieldTwice() {
        assertEquals(PoseMirror.FIELDS.size(), new HashSet<>(PoseMirror.FIELDS).size());
    }

    @Test
    void theCopyRidesThePlayersVehicleButCarriesNoOne() {
        assertEquals(List.of("passengers"), PoseMirror.NOT_MIRRORED);
    }

    /** LivingEntityRenderer and GeoEntityRenderer (1.21.1 / 4.9.6): a passenger of a vehicle that seats it is drawn with no limb swing at all. */
    private static float limbSwingAmount(boolean passenger, boolean vehicleSeats, float walkSpeed) {
        return passenger && vehicleSeats ? 0f : walkSpeed;
    }

    @Test
    void aCopyInABoatStopsWalkingAndStandsStillForGeckoLib() {
        // the boat moves the rider, so the rider's own walk speed rises: the copy ran on the spot until it rode the vehicle too
        PoseMirror.Motion rowing = PoseMirror.Motion.between(10.3, 62, 5, 10.0, 62, 5);
        assertFalse(geckoLibMoving(rowing, limbSwingAmount(true, true, 0.8f)));
        assertTrue(geckoLibMoving(rowing, limbSwingAmount(false, true, 0.8f)), "on foot it still walks");
    }
}

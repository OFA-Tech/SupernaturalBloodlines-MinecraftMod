package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Copies what a hidden creature needs from its player so the creature moves as the player does: the one place that touches both. The list of fields is
 * pinned by a unit test; the copy itself is the one part of the render that cannot be tested without a client.
 */
public final class PoseMirror {
    public static final List<String> FIELDS = List.of("position", "yRot", "yBodyRot", "yHeadRot", "xRot", "pose", "sneaking", "sprinting", "swimming", "onGround",
            "walkAnimationPosition", "walkAnimationSpeed", "swingTime", "hurtTime", "deathTime", "tickCount", "deltaMovement", "inWater", "fallFlying", "vehicle");

    private static final int FLAG_FALL_FLYING = 7;

    /**
     * What the copy's delta movement is set to. The copy is never ticked, so nothing moves it, and GeckoLib reads the delta movement of the entity (not its walk
     * animation) to decide {@code isMoving}; another player's own delta is 0 on this client (players are not tracked for motion), so the motion is the
     * distance the player covered in the last tick, which is right for the local player and the others alike.
     */
    public record Motion(double x, double y, double z) {
        public static Motion between(double x, double y, double z, double xo, double yo, double zo) {
            return new Motion(x - xo, y - yo, z - zo);
        }
    }

    /**
     * The copy is never added to the world, so it carries no rider. Its vehicle is the player's, set on the field alone (the vehicle does not list the copy as a
     * passenger): the renderer of a passenger whose vehicle seats it (a boat, a minecart, a horse) sits it and drops its walk, the way vanilla's own player
     * renderer does; without it the copy ran on the spot, since a rider's walk animation counts the vehicle's motion.
     */
    public static final List<String> NOT_MIRRORED = List.of("passengers");

    private PoseMirror() {
    }

    /** A swing another mod plays on the player (Better Combat's attack) that the vanilla swing fields do not show: the copy starts its attack at the next draw. */
    public static void requestSwing() {
        FormActions.request();
    }

    public static void copy(Player from, LivingEntity to, float partialTick) {
        copy(from, to, partialTick, false);
    }

    /** {@code firstPersonArm}: the copy is drawn only as the arm seen from the first person, which the vanilla swing moves: no attack clip is started on it. */
    static void copy(Player from, LivingEntity to, float partialTick, boolean firstPersonArm) {
        FormActions.swing(from, to, firstPersonArm);
        to.setPos(from.getX(), from.getY(), from.getZ());
        to.xo = from.xo;
        to.yo = from.yo;
        to.zo = from.zo;
        to.xOld = from.xOld;
        to.yOld = from.yOld;
        to.zOld = from.zOld;
        to.setYRot(from.getYRot());
        to.yRotO = from.yRotO;
        to.yBodyRot = from.yBodyRot;
        to.yBodyRotO = from.yBodyRotO;
        to.yHeadRot = from.yHeadRot;
        to.yHeadRotO = from.yHeadRotO;
        to.setXRot(from.getXRot());
        to.xRotO = from.xRotO;
        to.setPose(from.getPose());
        to.setShiftKeyDown(from.isShiftKeyDown());
        to.setSprinting(from.isSprinting());
        to.setSwimming(from.isSwimming());
        to.setOnGround(from.onGround());
        Motion m = Motion.between(from.getX(), from.getY(), from.getZ(), from.xo, from.yo, from.zo);
        to.setDeltaMovement(m.x(), m.y(), m.z());
        to.wasTouchingWater = from.isInWater();
        to.setSharedFlag(FLAG_FALL_FLYING, from.isFallFlying());
        to.fallDistance = from.fallDistance;
        to.walkAnimation.position = from.walkAnimation.position();
        to.walkAnimation.speed = from.walkAnimation.speed();
        to.walkAnimation.speedOld = from.walkAnimation.speed(0);
        to.swingTime = from.swingTime;
        to.swinging = from.swinging;
        to.swingingArm = from.swingingArm;
        to.attackAnim = from.attackAnim;
        to.oAttackAnim = from.oAttackAnim;
        to.hurtTime = from.hurtTime;
        to.hurtDuration = from.hurtDuration;
        to.deathTime = from.deathTime;
        to.tickCount = from.tickCount;
        // the arm seen from the first person is never seated
        to.vehicle = firstPersonArm ? null : from.getVehicle();
        FormActions.state(from, to, partialTick);
    }

    /**
     * After the copy is drawn: its vehicle let go again. The field alone was set (the vehicle never listed the copy), so a copy discarded or dismounted while
     * still holding it would have the real boat drop a passenger it never had ({@code removeVehicle}). Call in a finally after every draw.
     */
    public static void release(net.minecraft.world.entity.Entity copy) {
        copy.vehicle = null;
    }
}

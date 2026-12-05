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
            "walkAnimationPosition", "walkAnimationSpeed", "swingTime", "hurtTime", "deathTime", "tickCount");

    /** The copy is never added to the world, so it cannot ride a mount or carry a rider: both are left as they are. */
    public static final List<String> NOT_MIRRORED = List.of("vehicle", "passengers");

    private PoseMirror() {
    }

    public static void copy(Player from, LivingEntity to, float partialTick) {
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
    }
}

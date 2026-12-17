package net.ofatech.supernaturalbloodlines.compat.render;

import net.minecraft.world.entity.HumanoidArm;

/**
 * What a body of ours or a creature copy does with its arms while its player is in a boat, once the boat's own paddles have been read: which arm pulls, how
 * hard, and what that leaves of the other arm and of the body. Pure, so the seated pose is a rule a unit test can read rather than only a running client
 * showing it. {@code leftPull} and {@code rightPull} are each a paddle's pull, clamped by {@link BoatSeating#clamp}.
 */
public record SeatedArms(HumanoidArm pulling, float leftPull, float rightPull, boolean leftHanded) {
    /** Nothing is being pulled: the arms rest at the grip and the body sits up. */
    public static SeatedArms idle(HumanoidArm mainArm, boolean leftHanded) {
        return new SeatedArms(mainArm, 0.0F, 0.0F, leftHanded);
    }

    /** Whether either paddle is being pulled at all; an idle seat still poses the arms at the grip. */
    public boolean rowing() {
        return leftPull > 0.0F || rightPull > 0.0F;
    }

    /** The degrees forward of the body this arm reaches, from its own paddle's pull. */
    public float armDegrees(boolean left) {
        return BoatSeating.armDegrees(left ? leftPull : rightPull);
    }

    /** The degrees the body leans, from the harder of the two paddles: a pull on either leans the rider. */
    public float bodyDegrees() {
        return BoatSeating.bodyDegrees(Math.max(leftPull, rightPull));
    }
}
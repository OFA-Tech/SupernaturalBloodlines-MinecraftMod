package net.ofatech.supernaturalbloodlines.compat.render;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.vehicle.Boat;

/**
 * What the boat a player is in is doing, read off the boat each frame so a body of ours or a creature copy can pose as its rider does: whether the player is
 * still a passenger, how hard each paddle is pulled and which paddle that is. A boat that is not a {@link Boat} (a modded one) is left as it is rather than
 * guessed at. Render thread only.
 */
public final class BoatPaddles {
    /**
     * How much of a paddle's pull the frame shows. A paddle returns to rest on its own ({@code Boat.setPaddleState(false)} when the key is up), so the pull of
     * the frame before is kept and the two blended: without this the arm snaps back the moment the key is up, which reads as a twitch rather than a stroke.
     */
    private static final float KEEP = 0.75F;

    private static float leftPull;
    private static float rightPull;
    private static boolean leftHanded;
    private static boolean seated;

    private BoatPaddles() {
    }

    /** Read the boat of {@code player} now, once per frame before the body is drawn. */
    public static void read(AbstractClientPlayer player, float partialTick) {
        Entity vehicle = player == null ? null : player.getVehicle();
        if (!(vehicle instanceof Boat boat) || !carries(boat, player)) {
            // not in a boat, or the boat no longer carries this player (dismounted): the seat is gone this frame
            forget();
            return;
        }
        boolean leftHanded = player.getMainArm() == HumanoidArm.LEFT;
        // the main hand is on the near paddle, so which side that is depends on which hand is main
        boolean nearIsLeft = BoatSeating.mainHandIsLeftPaddle(leftHanded);
        float near = pullOf(boat, nearIsLeft);
        float far = pullOf(boat, !nearIsLeft);
        // the left paddle is the near one for a right-handed rider
        leftPull = blend(leftPull, nearIsLeft ? near : far, partialTick);
        rightPull = blend(rightPull, nearIsLeft ? far : near, partialTick);
        BoatPaddles.leftHanded = leftHanded;
        seated = true;
    }

    private static boolean carries(Boat boat, Entity rider) {
        for (Entity e : boat.getPassengers()) {
            if (e.getUUID().equals(rider.getUUID())) {
                return true;
            }
        }
        return false;
    }

    /** The pull of one paddle, clamped to a full stroke. */
    private static float pullOf(Boat boat, boolean left) {
        return Mth.clamp(boat.getPaddleState(left ? Boat.PADDLE_LEFT : Boat.PADDLE_RIGHT) ? 1.0F : 0.0F, 0.0F, BoatSeating.FULL_PULL);
    }

    /** The pull the frame shows: the paddle's own, or the frame before's kept back when the paddle is at rest. */
    private static float blend(float before, float pull, float partialTick) {
        float kept = pull > 0.0F ? pull : before * KEEP;
        return BoatSeating.blend(before, kept, partialTick);
    }

    private static void forget() {
        leftPull = 0.0F;
        rightPull = 0.0F;
        seated = false;
    }

    /** Whether the player is still a passenger of a boat right now. */
    public static boolean seated() {
        return seated;
    }

    /** Forget what was read (a player leaving, as the render events clear their own state). */
    public static void clear() {
        forget();
    }

    /** The seated arms from the paddles read last frame, or null when no boat is being ridden. */
    public static SeatedArms armsOf(AbstractClientPlayer player) {
        if (!seated || player == null) {
            return null;
        }
        HumanoidArm main = player.getMainArm();
        // the paddle the rider pulls harder is the one that arm is on
        HumanoidArm pulling = leftPull >= rightPull ? (leftHanded ? HumanoidArm.LEFT : HumanoidArm.RIGHT)
                : (leftHanded ? HumanoidArm.RIGHT : HumanoidArm.LEFT);
        return new SeatedArms(pulling, leftPull, rightPull, leftHanded);
    }
}
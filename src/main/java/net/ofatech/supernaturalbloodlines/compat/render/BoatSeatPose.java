package net.ofatech.supernaturalbloodlines.compat.render;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * The seated pose of a creature copy whose model is a humanoid one, while its player is in a boat. The player's own seat is vanilla's (a passenger keeps
 * STANDING and the boat places it); what is added here is the arms and the lean, read off the boat's paddles by {@link BoatPaddles}: each arm reaches by its
 * own paddle's pull, the body leans back as the pull lands. The pose is taken for one draw and put back after, the way {@code BlockFollow} takes a block pose.
 * Render thread only.
 */
public final class BoatSeatPose {
    private BoatSeatPose() {
    }

    /** What was taken for the draw, to put back after it. */
    public record Taken(HumanoidModel<?> model, float rightArmX, float leftArmX, float bodyX) {
    }

    /**
     * Pose {@code copy}'s humanoid model for the seat, or null when there is no seat or the model is not a humanoid one. The caller must {@link #restore}
     * after the draw.
     */
    public static Taken take(AbstractClientPlayer player, LivingEntity copy, SeatedArms arms) {
        if (arms == null || copy == null) {
            return null;
        }
        HumanoidModel<?> model = humanoidModel(copy);
        if (model == null) {
            return null;
        }
        Taken taken = new Taken(model, model.rightArm.xRot, model.leftArm.xRot, model.body.xRot);
        // the arms reach forward of the body by their own paddle's pull; the body leans back as the harder pull lands
        model.rightArm.xRot = -arms.armDegrees(false);
        model.leftArm.xRot = -arms.armDegrees(true);
        model.body.xRot = arms.bodyDegrees();
        return taken;
    }

    /** Put back what {@link #take} took. */
    public static void restore(Taken taken) {
        if (taken == null) {
            return;
        }
        try {
            taken.model().rightArm.xRot = taken.rightArmX();
            taken.model().leftArm.xRot = taken.leftArmX();
            taken.model().body.xRot = taken.bodyX();
        } catch (RuntimeException | LinkageError e) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: putting back the seated pose failed ({}); the next draw poses it again", e.toString());
        }
    }

    /** The copy's humanoid model, or null when its model is not a humanoid one. */
    private static HumanoidModel<?> humanoidModel(LivingEntity copy) {
        net.minecraft.client.renderer.entity.EntityRenderer<?> renderer =
                net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(copy);
        if (renderer instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer<?, ?> living
                && living.getModel() instanceof HumanoidModel<?> humanoid) {
            return humanoid;
        }
        return null;
    }
}
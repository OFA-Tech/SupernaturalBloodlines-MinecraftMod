package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.ofatech.supernaturalbloodlines.core.raceform.SeatPose;

/**
 * The oars a vanilla-model copy (a zombie, a skeleton, a piglin) rows with while its player is in a boat. Its arms are set by the model's own setupAnim (a
 * zombie's raises them after vanilla's riding pose), so they are put on the oars just before the model is drawn ({@code RowingArmsMixin}), only while a copy
 * of ours is being drawn. Render thread only.
 */
public final class RowingCopy {
    private static float[] reach;

    private RowingCopy() {
    }

    /** Before the copy is drawn: each arm's reach from its own oar, or nothing when the player is not in a boat. Pair with {@link #end}. */
    static void begin(Player player, float partialTick) {
        reach = player.getVehicle() instanceof Boat boat
                ? new float[] {SeatPose.rowArm(boat.getRowingTime(Boat.PADDLE_LEFT, partialTick)), SeatPose.rowArm(boat.getRowingTime(Boat.PADDLE_RIGHT, partialTick))}
                : null;
    }

    static void end() {
        reach = null;
    }

    /** From the mixin, as a humanoid model is about to be drawn: its arms on the oars while a rowing copy is drawn (forward is negative on a model part). */
    public static void pose(HumanoidModel<?> model) {
        float[] r = reach;
        if (r == null) {
            return;
        }
        model.leftArm.xRot = -r[0];
        model.rightArm.xRot = -r[1];
        model.leftArm.yRot = 0F;
        model.rightArm.yRot = 0F;
    }
}

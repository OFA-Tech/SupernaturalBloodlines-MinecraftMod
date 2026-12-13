package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.ofatech.supernaturalbloodlines.compat.swordblocking.SwordBlockingExempt;

/**
 * Makes our bodies and creature copies follow a block (a sword under Sword Blocking Mechanics, a shield): the player model takes SBM's block pose in that mod's own
 * mixin on the player's model, which a body drawn instead of the player never sees. A body of ours with arms raises its guarding arm ({@code BoneMotion.guard}), a
 * creature copy with a vanilla humanoid model takes the vanilla block arm pose, and a body or creature that cannot move its arms (a wolf, the drake, a GeckoLib creature
 * playing its own clips) braces as one piece, the way {@link RollFollow} turns a body for a dodge roll. First person is left to SBM.
 */
public final class BlockFollow {
    private static final TagKey<Item> SBM_BLOCKING = TagKey.create(net.minecraft.core.registries.Registries.ITEM, SwordBlockingExempt.SBM_TAG);
    /** The brace of a body that cannot raise an arm: it leans back from the blow and settles a little. */
    private static final float BRACE_DEGREES = 14.0F;
    private static final float BRACE_DROP = 0.1F;

    private BlockFollow() {
    }

    /** Whether the player holds up a block now: an item whose use is the block (a shield), or a sword SBM blocks with (an item that keeps its own right-click does not). */
    public static boolean blocking(Player player) {
        if (player == null || !player.isUsingItem()) {
            return false;
        }
        ItemStack used = player.getUseItem();
        return used.getUseAnimation() == UseAnim.BLOCK || used.is(SBM_BLOCKING) && !SwordBlockingExempt.hasOwnUse(used);
    }

    /** The arm that holds the block: the arm of the hand in use. */
    public static HumanoidArm guardArm(Player player) {
        HumanoidArm main = player.getMainArm();
        return player.getUsedItemHand() == InteractionHand.MAIN_HAND ? main : main.getOpposite();
    }

    /** For a body drawn with the pose stack turned to the body's yaw and not yet flipped (as {@link RollFollow#apply}): the brace while blocking. {@code middle}: blocks. */
    public static void brace(PoseStack pose, Player player, float middle) {
        if (!blocking(player)) {
            return;
        }
        pose.translate(0.0F, middle - BRACE_DROP, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(-BRACE_DEGREES));
        pose.translate(0.0F, -middle, 0.0F);
    }

    /** For a creature copy drawn by the dispatcher (which turns it itself): turns to the player's body yaw, braces, and turns back, as {@link RollFollow#applyAround}. */
    public static void braceAround(PoseStack pose, AbstractClientPlayer player, LivingEntity copy, float partial, float scale) {
        if (!blocking(player)) {
            return;
        }
        float yaw = 180.0F - Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        brace(pose, player, copy.getBbHeight() * scale * 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
    }

    /**
     * A vanilla humanoid copy's arm poses for one draw: the guarding arm in the vanilla block pose while blocking. Returns the poses it had, for {@link #restore}
     * after the draw (a mob renderer does not set them itself, so a pose left behind would stay).
     */
    public static HumanoidModel.ArmPose[] pose(HumanoidModel<?> model, Player player) {
        HumanoidModel.ArmPose[] before = {model.rightArmPose, model.leftArmPose};
        if (blocking(player)) {
            if (guardArm(player) == HumanoidArm.RIGHT) {
                model.rightArmPose = HumanoidModel.ArmPose.BLOCK;
            } else {
                model.leftArmPose = HumanoidModel.ArmPose.BLOCK;
            }
        }
        return before;
    }

    public static void restore(HumanoidModel<?> model, HumanoidModel.ArmPose[] before) {
        model.rightArmPose = before[0];
        model.leftArmPose = before[1];
    }
}

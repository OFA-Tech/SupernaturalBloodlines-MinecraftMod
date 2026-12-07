package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.core.raceform.HeldSpots;
import net.ofatech.supernaturalbloodlines.core.raceform.HeldSpots.Anchor;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.HeldSpot;

/**
 * Draws what the player holds on a creature that has no hand to put it in, at the spot of its family's look (looks.json {@code held}). The same item routine
 * serves every anchor: the pose is in a frame with y up and the front at -z, where the spot is, and the item is turned across the body, scaled and drawn the way a
 * hand-held item is ({@link CopyHands#itemInArmFrame}).
 */
public final class HeldItemSpot {
    private HeldItemSpot() {
    }

    /** A hand or head spot that finds no bone falls back to the front of the body, small, as a mouth carrier would hold it. */
    static HeldSpot onBody(HeldSpot spot) {
        if (spot.anchor() == Anchor.BODY) {
            return spot;
        }
        boolean hand = spot.anchor() == Anchor.HAND;
        return new HeldSpot(Anchor.BODY, hand ? spot.x() : 0.0F, hand ? spot.y() : 0.55F, hand ? spot.z() : 0.5F, spot.yaw(), spot.rot(), spot.scale(), spot.grip(), spot.hideOff());
    }

    /** Which side of the creature the main hand's item is on: +1 for the right, -1 for the left. */
    public static float side(Player player) {
        return player.getMainArm() == HumanoidArm.LEFT ? -1.0F : 1.0F;
    }

    /**
     * On the body: {@code pose} is at the player's feet; the item is drawn {@code spot} away from there, turned with the body, no bigger than
     * {@link HeldSpots#MAX_SHARE} of the creature's height. The off-hand item goes to the other side unless the spot hides it.
     */
    public static void draw(Player player, HeldSpot spot, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        HeldSpot at = onBody(spot);
        float width = player.getBbWidth();
        float height = player.getBbHeight();
        float scale = HeldSpots.itemScale(at.scale(), height);
        float bodyYaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        ItemStack main = player.getMainHandItem();
        ItemStack off = at.hideOff() ? ItemStack.EMPTY : player.getOffhandItem();
        boolean mainLeft = side(player) < 0;
        pose.pushPose();
        try {
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            for (boolean isMain : new boolean[] {true, false}) {
                ItemStack stack = isMain ? main : off;
                if (stack.isEmpty()) {
                    continue;
                }
                boolean left = isMain == mainLeft;
                float sign = left ? -1.0F : 1.0F;
                pose.pushPose();
                pose.translate(at.x() * sign * width, at.y() * height, -at.z() * width);
                item(player, stack, left, at, scale, pose, buffers, light);
                pose.popPose();
            }
        } finally {
            pose.popPose();
        }
    }

    /** The item at {@code pose}, a frame with y up and the front at -z; {@code spot} gives the turn and the grip, {@code scale} the size. */
    public static void item(Player player, ItemStack stack, boolean left, HeldSpot spot, float scale, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(spot.yaw()));
        pose.mulPose(Axis.XP.rotationDegrees(spot.rot()));
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, 0.0F, spot.grip() * scale);
        CopyHands.itemInArmFrame(player, stack, left, 0.0F, scale, pose, buffers, light);
        pose.popPose();
    }
}

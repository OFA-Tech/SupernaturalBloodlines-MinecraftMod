package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.HeldSpot;

/** Draws what the player holds at a fixed spot on a creature copy (the creature has no hand to put it in). The spot is the family's, from looks.json. */
public final class HeldItemSpot {
    private HeldItemSpot() {
    }

    /** {@code pose} is at the player's feet; the item is drawn {@code spot} away from there, turned with the body. */
    public static void draw(Player player, HeldSpot spot, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            return;
        }
        pose.pushPose();
        try {
            float bodyYaw = net.minecraft.util.Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            pose.translate(spot.x(), spot.y(), spot.z());
            pose.mulPose(Axis.XP.rotationDegrees(spot.rot()));
            Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer()
                    .renderItem(player, stack, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, pose, buffers, light);
        } finally {
            pose.popPose();
        }
    }
}

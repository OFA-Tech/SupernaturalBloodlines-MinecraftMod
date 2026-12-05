package net.ofatech.supernaturalbloodlines.parts.artifacts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.parts.artifacts.BookPose;
import net.ofatech.supernaturalbloodlines.shared.hub.WornBook;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Draws the worn Art of Witchcraft at the hip (Curios). Client only; load it only when Curios and Modopedia are loaded. */
public final class BookRenderer implements ICurioRenderer {
    private BookRenderer() {
    }

    public static void register() {
        var item = BuiltInRegistries.ITEM.get(WornBook.ITEM);
        if (item != net.minecraft.world.item.Items.AIR) {
            CuriosRendererRegistry.register(item, BookRenderer::new);
        }
    }

    @Override
    public <T extends LivingEntity, M extends net.minecraft.client.model.EntityModel<T>> void render(ItemStack stack, SlotContext slot,
            PoseStack poses, RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount,
            float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        LivingEntity wearer = slot.entity();
        if (!WornBook.isTheBook(stack) || !(parent.getModel() instanceof PlayerModel<?> player)
                || !BookPose.drawn(wearer.isInvisible(), wearer.isSpectator(), player.body.visible)) {
            return;
        }
        poses.pushPose();
        // the body part's own transform follows a sneak (the torso leans), so the book leans with it
        player.body.translateAndRotate(poses);
        poses.translate(BookPose.X, BookPose.Y, BookPose.Z);
        poses.mulPose(Axis.YP.rotationDegrees(BookPose.TURN_DEGREES));
        poses.scale(BookPose.SCALE, BookPose.SCALE, BookPose.SCALE);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, poses, buffers,
                wearer.level(), wearer.getId());
        poses.popPose();
    }
}

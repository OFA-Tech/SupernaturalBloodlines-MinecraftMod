package net.ofatech.supernaturalbloodlines.parts.artifacts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.RingPose;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/**
 * Draws the worn jewellery in the third person (Curios): rings on the hand, bracelets on the wrist, lockets on the chest. Client only; load it only when
 * Curios is loaded. Curios' own layer skips a piece whose "show" toggle is off and calls this once per slot, so the slot index says which hand.
 */
public final class RingRenderers implements ICurioRenderer {
    private static final RingRenderers INSTANCE = new RingRenderers();

    private RingRenderers() {
    }

    public static void register() {
        for (var list : java.util.List.of(RingPose.RINGS, RingPose.BRACELETS, RingPose.NECKLACES)) {
            for (String piece : list) {
                // the Moon pieces are not registered without Werewolves
                BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, piece))
                        .ifPresent((Item item) -> CuriosRendererRegistry.register(item, () -> INSTANCE));
            }
        }
    }

    @Override
    public <T extends LivingEntity, M extends net.minecraft.client.model.EntityModel<T>> void render(ItemStack stack, SlotContext slot,
            PoseStack poses, RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount,
            float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        LivingEntity wearer = slot.entity();
        if (!(parent.getModel() instanceof PlayerModel<?> player) || wearer.isInvisible() || wearer.isSpectator()) {
            return;
        }
        if (RingDraw.necklaceOf(stack) != null) {
            if (player.body.visible) {
                RingDraw.drawNecklace(poses, buffers, light, stack, player.body);
            }
            return;
        }
        boolean left = RingPose.left(slot.index());
        ModelPart arm = left ? player.leftArm : player.rightArm;
        if (!arm.visible) {
            return;
        }
        boolean slim = wearer instanceof AbstractClientPlayer p && p.getSkin().model() == PlayerSkin.Model.SLIM;
        RingDraw.draw(poses, buffers, light, stack, slim, left, arm);
        RingDraw.drawBracelet(poses, buffers, light, stack, slim, left, arm);
    }
}

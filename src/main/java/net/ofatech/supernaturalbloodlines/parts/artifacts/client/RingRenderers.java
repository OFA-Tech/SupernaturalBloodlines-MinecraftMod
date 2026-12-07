package net.ofatech.supernaturalbloodlines.parts.artifacts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.RingPose;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/**
 * Draws the three rings on the arm in the third person (Curios). Client only; load it only when Curios is loaded. Curios' own layer skips a ring whose
 * "show" toggle is off and calls this once per ring slot, so the slot index says which hand.
 */
public final class RingRenderers implements ICurioRenderer {
    private final String ring;

    private RingRenderers(String ring) {
        this.ring = ring;
    }

    public static void register() {
        CuriosRendererRegistry.register(ArtifactItems.SUN_RING.get(), () -> new RingRenderers("sun_ring"));
        if (ArtifactItems.MOON_RING != null) {
            CuriosRendererRegistry.register(ArtifactItems.MOON_RING.get(), () -> new RingRenderers("moon_ring"));
        }
        CuriosRendererRegistry.register(ArtifactItems.RESURRECTION_RING.get(), () -> new RingRenderers("resurrection_ring"));
    }

    @Override
    public <T extends LivingEntity, M extends net.minecraft.client.model.EntityModel<T>> void render(ItemStack stack, SlotContext slot,
            PoseStack poses, RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount,
            float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        LivingEntity wearer = slot.entity();
        if (!(parent.getModel() instanceof PlayerModel<?> player) || wearer.isInvisible() || wearer.isSpectator()) {
            return;
        }
        boolean left = RingPose.left(slot.index());
        ModelPart arm = left ? player.leftArm : player.rightArm;
        if (!arm.visible) {
            return;
        }
        boolean slim = wearer instanceof AbstractClientPlayer p && p.getSkin().model() == PlayerSkin.Model.SLIM;
        RingDraw.draw(poses, buffers, light, ring, slim, left, arm, RingDraw.armored(wearer));
    }
}

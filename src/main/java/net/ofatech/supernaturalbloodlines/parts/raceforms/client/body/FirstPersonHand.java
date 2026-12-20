package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.ofatech.supernaturalbloodlines.compat.render.RenderDebug;
import net.ofatech.supernaturalbloodlines.compat.skinlayers.SkinLayersGuard;
import net.ofatech.supernaturalbloodlines.core.raceform.ArmBox;
import net.ofatech.supernaturalbloodlines.core.raceform.ArmColour;
import net.ofatech.supernaturalbloodlines.core.raceform.Tint;

/**
 * The arm seen from the first person when the player is drawn as a creature copy. A creature whose model is a humanoid one has its own arm part: that is
 * drawn with the creature's texture (the vanilla way: the arm set up without a walk, upright). Any other model (GeckoLib's bones have no arm part to pick
 * out) gets the player's arm shape in one flat colour, the average of the creature's texture, so the skin of the human is not seen on a lizard. The
 * pose stack is the one the vanilla first-person swing already moved, so a click or a block being broken still swings the arm.
 */
final class FirstPersonHand {
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final Map<ResourceLocation, Integer> COLOURS = new HashMap<>();

    private FirstPersonHand() {
    }

    /** @return true when an arm was drawn (the event is then cancelled by the caller) */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static boolean draw(RenderArmEvent e, AbstractClientPlayer player, LivingEntity copy, int tint) {
        MultiBufferSource buffers = tint == Tint.NONE ? e.getMultiBufferSource() : new TintedBuffers(e.getMultiBufferSource(), tint);
        EntityRenderer<LivingEntity> renderer = (EntityRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(copy);
        if (renderer instanceof LivingEntityRenderer<?, ?> living && living.getModel() instanceof HumanoidModel<?> humanoid) {
            HumanoidModel<LivingEntity> model = (HumanoidModel<LivingEntity>) humanoid;
            prepare(model, copy);
            ModelPart arm = e.getArm() == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
            arm.render(e.getPoseStack(), buffers.getBuffer(RenderType.entityCutoutNoCull(renderer.getTextureLocation(copy))), e.getPackedLight(), OverlayTexture.NO_OVERLAY);
            ring(e, player, arm);
            return true;
        }
        if (ModList.get().isLoaded("geckolib") && FirstPersonGeoArm.draw(e, player, copy, renderer, buffers)) {
            return true;
        }
        if (player.getData(net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved.POSSESSED).active()) {
            // a possessed mob with no arm (a wolf, a spider): no arm at all, not the player's arm in the mob's colour
            return true;
        }
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer own)) {
            return false;
        }
        PlayerModel<AbstractClientPlayer> model = own.getModel();
        prepare(model, player);
        ModelPart arm = e.getArm() == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        RenderDebug.once("arm-flat-" + renderer.getClass().getName(), () -> "first-person arm: flat colour of " + renderer.getClass().getName());
        if (ModList.get().isLoaded("skinlayers3d")) {
            SkinLayersGuard.strip(arm);
        }
        int rgb = colourOf(renderer.getTextureLocation(copy));
        int argb = tint == Tint.NONE ? 0xFF000000 | rgb : Tint.multiply(0xFF000000 | rgb, tint);
        arm.render(e.getPoseStack(), e.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(WHITE)), e.getPackedLight(), OverlayTexture.NO_OVERLAY, argb);
        ring(e, player, arm);
        return true;
    }

    /** The worn ring on the arm just drawn (the event is cancelled here, so the ring listener never sees it): from the same arm part, the same pose stack. */
    static void ring(RenderArmEvent e, AbstractClientPlayer player, ModelPart arm) {
        boolean left = e.getArm() == HumanoidArm.LEFT;
        e.getPoseStack().pushPose();
        try {
            arm.translateAndRotate(e.getPoseStack());
            ArmBox box = CopyHands.boxOf(arm);
            CopyHands.ringAtPart(player, left, box == null ? CopyHands.classic(left) : box, false, e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight());
        } finally {
            e.getPoseStack().popPose();
        }
    }

    static <T extends LivingEntity> void prepare(HumanoidModel<T> model, T entity) {
        model.attackTime = 0.0F;
        model.crouching = false;
        model.swimAmount = 0.0F;
        model.setupAnim(entity, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        model.rightArm.xRot = 0.0F;
        model.leftArm.xRot = 0.0F;
    }

    private static int colourOf(ResourceLocation texture) {
        return COLOURS.computeIfAbsent(texture, t -> {
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(t); NativeImage image = NativeImage.read(in)) {
                int[] argb = new int[image.getWidth() * image.getHeight()];
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        int abgr = image.getPixelRGBA(x, y);
                        argb[y * image.getWidth() + x] = (abgr & 0xFF00FF00) | ((abgr & 0xFF) << 16) | ((abgr >> 16) & 0xFF);
                    }
                }
                return ArmColour.average(argb);
            } catch (IOException | RuntimeException ex) {
                return ArmColour.FALLBACK;
            }
        });
    }
}

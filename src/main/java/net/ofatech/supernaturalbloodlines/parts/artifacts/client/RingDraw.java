package net.ofatech.supernaturalbloodlines.parts.artifacts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.RingPose;
import org.jetbrains.annotations.Nullable;

/** Draws one worn ring on an arm part, for every way a ring gets to the screen (Curios, Accessories, the first person arm). Links no optional mod. */
public final class RingDraw {
    private RingDraw() {
    }

    private static ModelResourceLocation model(String ring, boolean slim, boolean left) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, RingPose.modelFile(ring, slim, left)));
    }

    /** Mod bus: the four arm variants of each ring are not used by any block or item model, so they must be asked for. */
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (String ring : RingPose.RINGS) {
            for (int variant = 0; variant < 4; variant++) {
                event.register(model(ring, (variant & 1) != 0, (variant & 2) != 0));
            }
        }
    }

    /** The worn-model name of a ring item, or null for anything else (the Moon Ring's item is null without Werewolves). */
    @Nullable
    public static String ringOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.is(ArtifactItems.SUN_RING.get())) {
            return "sun_ring";
        }
        if (ArtifactItems.MOON_RING != null && stack.is(ArtifactItems.MOON_RING.get())) {
            return "moon_ring";
        }
        return stack.is(ArtifactItems.RESURRECTION_RING.get()) ? "resurrection_ring" : null;
    }

    /** Chest armor draws a shell one pixel out from the arm, which would hide the band. The first person arm has no armor. */
    public static boolean armored(LivingEntity wearer) {
        return wearer.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ArmorItem;
    }

    /** The ring on the hand end of {@code arm}: it follows the arm's swing, sneak and use pose because it is placed from the arm part itself. */
    public static void draw(PoseStack poses, MultiBufferSource buffers, int light, String ring, boolean slim, boolean left, ModelPart arm, boolean armored) {
        poses.pushPose();
        arm.translateAndRotate(poses);
        poses.translate(RingPose.offsetX(slim, left) / 16f, RingPose.Y / 16f, 0f);
        drawAt(poses, buffers, light, ring, slim, left, RingPose.onPlayer(slim, armored));
        poses.popPose();
    }

    /**
     * The ring with {@code poses} at the middle of the arm cube at the ring's height, in the frame of a vanilla arm part (y down the arm): moved out to the back
     * of the hand and to its front finger by {@code at}, and drawn small by it. The model is not stretched, so it is one small ring and never a cuff.
     */
    public static void drawAt(PoseStack poses, MultiBufferSource buffers, int light, String ring, boolean slim, boolean left, RingPose.Placement at) {
        BakedModel baked = Minecraft.getInstance().getModelManager().getModel(model(ring, slim, left));
        poses.pushPose();
        poses.translate((left ? at.out() : -at.out()) / 16f, 0f, at.z() / 16f);
        poses.mulPose(Axis.XP.rotationDegrees(180f));
        poses.scale(at.scale(), at.scale(), at.scale());
        poses.translate(-0.5f, -0.5f, -0.5f);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(poses.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()),
                null, baked, 1f, 1f, 1f, light, OverlayTexture.NO_OVERLAY);
        poses.popPose();
    }
}

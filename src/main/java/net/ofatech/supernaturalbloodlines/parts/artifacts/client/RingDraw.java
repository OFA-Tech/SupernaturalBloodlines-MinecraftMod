package net.ofatech.supernaturalbloodlines.parts.artifacts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.RingPose;
import org.jetbrains.annotations.Nullable;

/**
 * Draws one worn piece of jewellery (a ring on the end of the hand, a bracelet round the wrist, a locket on the chest), for every way it gets to the
 * screen (Curios, Accessories, the first person arm), in the stack's metal. Links no optional mod.
 */
public final class RingDraw {
    private RingDraw() {
    }

    private static ModelResourceLocation model(String file) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, file));
    }

    /** Mod bus: the worn models are not used by any block or item model, so they must be asked for: each arm variant and each metal's child. */
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (String piece : RingPose.RINGS) {
            registerArms(event, piece);
        }
        for (String piece : RingPose.BRACELETS) {
            registerArms(event, piece);
        }
        for (String piece : RingPose.NECKLACES) {
            for (String metal : RingPose.METALS) {
                event.register(model(RingPose.modelFile(piece, false, false, metal)));
            }
        }
    }

    private static void registerArms(ModelEvent.RegisterAdditional event, String piece) {
        for (int variant = 0; variant < 4; variant++) {
            for (String metal : RingPose.METALS) {
                event.register(model(RingPose.modelFile(piece, (variant & 1) != 0, (variant & 2) != 0, metal)));
            }
        }
    }

    /** The worn-model name of a piece of ours ({@code sun_ring}, {@code vervain_bracelet}...), or null for anything else. */
    @Nullable
    public static String pieceOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals(SupernaturalBloodlines.MODID)) {
            return null;
        }
        String path = id.getPath();
        return RingPose.RINGS.contains(path) || RingPose.BRACELETS.contains(path) || RingPose.NECKLACES.contains(path) ? path : null;
    }

    /** The worn-model name of a ring, or null for anything else (a bracelet or locket is not a ring). */
    @Nullable
    public static String ringOf(ItemStack stack) {
        String piece = pieceOf(stack);
        return piece != null && RingPose.RINGS.contains(piece) ? piece : null;
    }

    @Nullable
    public static String braceletOf(ItemStack stack) {
        String piece = pieceOf(stack);
        return piece != null && RingPose.BRACELETS.contains(piece) ? piece : null;
    }

    @Nullable
    public static String necklaceOf(ItemStack stack) {
        String piece = pieceOf(stack);
        return piece != null && RingPose.NECKLACES.contains(piece) ? piece : null;
    }

    /** The model of {@code stack} worn on this arm, in its metal (a piece with no metal set shows its default, as its icon does). */
    private static BakedModel modelFor(ItemStack stack, String piece, boolean slim, boolean left) {
        String metal = ArtifactItems.metal(stack).name().toLowerCase(Locale.ROOT);
        return Minecraft.getInstance().getModelManager().getModel(model(RingPose.modelFile(piece, slim, left, metal)));
    }

    /** The ring on the end (fist) face of {@code arm}: it follows the arm's swing, sneak and use pose because it is placed from the arm part itself. */
    public static void draw(PoseStack poses, MultiBufferSource buffers, int light, ItemStack stack, boolean slim, boolean left, ModelPart arm) {
        String ring = ringOf(stack);
        if (ring == null) {
            return;
        }
        poses.pushPose();
        arm.translateAndRotate(poses);
        poses.translate(RingPose.offsetX(slim, left) / 16f, RingPose.END_Y / 16f, 0f);
        drawAt(poses, buffers, light, stack, slim, left, RingPose.onPlayer(slim));
        poses.popPose();
    }

    /**
     * The ring with {@code poses} at the middle of the end face of the arm, in the frame of a vanilla arm part (y down the arm): turned so its stone points down the
     * arm, away from the face, lying on the face near its front, and drawn small by {@code at}. The model is not stretched, so it is one small ring and never a cuff.
     */
    public static void drawAt(PoseStack poses, MultiBufferSource buffers, int light, ItemStack stack, boolean slim, boolean left, RingPose.Placement at) {
        String ring = ringOf(stack);
        if (ring == null) {
            return;
        }
        poses.pushPose();
        poses.translate(0f, at.out() / 16f, at.z() / 16f);
        poses.mulPose(Axis.ZP.rotationDegrees(RingPose.turnDegrees(left)));
        poses.scale(at.scale(), at.scale(), at.scale());
        poses.translate(-0.5f, -0.5f, -0.5f);
        render(poses, buffers, light, modelFor(stack, ring, slim, left));
        poses.popPose();
    }

    /**
     * The bracelet round the wrist of {@code arm}, one pixel up from the ring: drawn 1:1 in arm pixels (the model's centre on the band's centre), turned upright
     * (model y up, its +z to the front of the arm) so the band hugs the arm just outside the sleeve layer and its stone sits on the outer face.
     */
    public static void drawBracelet(PoseStack poses, MultiBufferSource buffers, int light, ItemStack stack, boolean slim, boolean left, ModelPart arm) {
        String bracelet = braceletOf(stack);
        if (bracelet == null) {
            return;
        }
        poses.pushPose();
        arm.translateAndRotate(poses);
        poses.translate(RingPose.offsetX(slim, left) / 16f, RingPose.BRACELET_Y / 16f, 0f);
        poses.scale(1f, -1f, -1f);
        poses.translate(-0.5f, -0.5f, -0.5f);
        render(poses, buffers, light, modelFor(stack, bracelet, slim, left));
        poses.popPose();
    }

    /** The locket on the chest, from {@code body}: the model's (8, 16, 8) is the top centre of the body, its +z the chest. */
    public static void drawNecklace(PoseStack poses, MultiBufferSource buffers, int light, ItemStack stack, ModelPart body) {
        String necklace = necklaceOf(stack);
        if (necklace == null) {
            return;
        }
        poses.pushPose();
        body.translateAndRotate(poses);
        poses.scale(1f, -1f, -1f);
        poses.translate(-0.5f, -1f, -0.5f);
        render(poses, buffers, light, modelFor(stack, necklace, false, false));
        poses.popPose();
    }

    private static void render(PoseStack poses, MultiBufferSource buffers, int light, BakedModel baked) {
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(poses.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()),
                null, baked, 1f, 1f, 1f, light, OverlayTexture.NO_OVERLAY);
    }
}

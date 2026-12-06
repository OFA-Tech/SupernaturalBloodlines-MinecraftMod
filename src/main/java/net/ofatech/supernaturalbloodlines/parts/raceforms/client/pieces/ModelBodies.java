package net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.BoneMotion;
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.core.raceform.Tint;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.RaceLook;

/**
 * The bodies of our own (a dragon, a beetle, a phoenix...), drawn in place of the player where no mob of any mod fits. Each is a Blockbench model
 * ({@code race_forms/geo/models/<name>.json}, {@code textures/entity/race_forms/models/<name>.png}); its bones move by their names ({@link BoneMotion}).
 * A body that cannot be baked is simply absent: {@link #has} says so and the race's pieces stand in.
 */
public final class ModelBodies {
    private record Baked(Geometry geometry, ModelPart root, Map<String, ModelPart> bones, ResourceLocation texture) {
    }

    private static final Map<String, Baked> BAKED = new LinkedHashMap<>();

    private ModelBodies() {
    }

    public static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "race_form_body_" + name), "main");
    }

    public static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/entity/race_forms/models/" + name + ".png");
    }

    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        for (String name : PieceNames.MODELS) {
            e.registerLayerDefinition(layer(name), () -> GeometryModels.layerDefinition(GeometryModels.load("models", name)));
        }
    }

    /** Bakes every body; one that fails is logged and left out. */
    public static void bake(EntityModelSet models) {
        BAKED.clear();
        for (String name : PieceNames.MODELS) {
            try {
                Geometry g = GeometryModels.load("models", name);
                ModelPart root = models.bakeLayer(layer(name));
                BAKED.put(name, new Baked(g, root, GeometryModels.bones(root, g), texture(name)));
            } catch (RuntimeException e) {
                SupernaturalBloodlines.LOGGER.warn("Race forms: the body {} could not be baked ({}); its races wear pieces", name, e.toString());
            }
        }
    }

    public static boolean has(String name) {
        return BAKED.containsKey(name);
    }

    /**
     * Draws the body at the player's feet ({@code pose} is there already). Returns false when there is no such body, so the caller can fall back.
     */
    public static boolean draw(String name, RaceLook look, AbstractClientPlayer p, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Baked b = BAKED.get(name);
        if (b == null) {
            return false;
        }
        float bodyYaw = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
        float headYaw = Mth.wrapDegrees(Mth.rotLerp(partial, p.yHeadRotO, p.yHeadRot) - bodyYaw);
        float pitch = Mth.lerp(partial, p.xRotO, p.getXRot());
        BoneMotion.Inputs in = new BoneMotion.Inputs(p.walkAnimation.position(partial), Math.min(1f, p.walkAnimation.speed(partial)), p.tickCount + partial, headYaw, pitch, p.onGround());
        for (Map.Entry<String, ModelPart> e : b.bones().entrySet()) {
            ModelPart part = e.getValue();
            part.resetPose();
            BoneMotion.Delta d = BoneMotion.of(e.getKey(), in);
            part.xRot += d.rx();
            part.yRot += d.ry();
            part.zRot += d.rz();
            part.y += d.dy();
            part.visible = !look.hide().contains(e.getKey());
        }
        pose.pushPose();
        try {
            float s = look.scale();
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
            pose.scale(-s, -s, s);
            pose.translate(0.0F, -1.501F, 0.0F);
            int rgb = look.tint() == Tint.NONE ? b.geometry().tint() : look.tint();
            int light2 = b.geometry().glow() ? 0xF000F0 : light;
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucent(b.texture()));
            b.root().render(pose, buffer, light2, OverlayTexture.NO_OVERLAY, 0xFF000000 | rgb);
        } finally {
            pose.popPose();
            b.bones().values().forEach(part -> part.visible = true);
        }
        return true;
    }
}

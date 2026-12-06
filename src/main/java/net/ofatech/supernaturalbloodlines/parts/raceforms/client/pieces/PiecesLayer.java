package net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.core.raceform.Tint;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FormLooks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.PieceRef;

/**
 * Wears the pieces of a player's race: horns, wings, tails, overlays, a halo. Which pieces is worked out every ten ticks by {@link FormLooks} (true form: the
 * race's own when no creature or body of ours stands in; human form: the catches of a wolf's eyes or an orc's tusks; a human-like race: the marks it always has),
 * and that already gives way to Werewolves', Vampirism's Disguise and Mimicry.
 */
public final class PiecesLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final Map<String, List<PieceModels.Mounted>> models;

    public PiecesLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, Map<String, List<PieceModels.Mounted>> models) {
        super(parent);
        this.models = models;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        FormLooks.of(player.getUUID()).ifPresent(entry -> {
            boolean legless = PieceNames.replacesLegs(entry.pieces().stream().map(PieceRef::name).toList());
            for (PieceRef ref : entry.pieces()) {
                if (PieceNames.FACE.contains(ref.name())) {
                    drawFace(pose, buffers, light, ref);
                    continue;
                }
                List<PieceModels.Mounted> mounts = models.get(ref.name());
                if (mounts != null) {
                    draw(pose, buffers, light, ref, mounts, legless);
                }
            }
        });
    }

    /**
     * A face piece is the player's own head drawn once more with the mask as its texture: the same cubes through the same transform, so it lies on the
     * face plane and moves with the head wherever an animation or another mod has put it. A glowing mark ({@link PieceNames#FACE_GLOW}) uses the additive
     * "eyes" render type (what a spider's glowing eyes use), where the dark of the mask adds nothing; a painted one ({@link PieceNames#FACE_PAINTED}, the
     * kakugan's black eyes and the veins) is first drawn over the skin as it is, lit like the skin.
     */
    private void drawFace(PoseStack pose, MultiBufferSource buffers, int light, PieceRef ref) {
        ResourceLocation mask = PieceModels.texture(ref.name());
        if (PieceNames.FACE_PAINTED.contains(ref.name())) {
            getParentModel().head.render(pose, buffers.getBuffer(RenderType.entityTranslucent(mask)), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
        }
        if (PieceNames.FACE_GLOW.contains(ref.name())) {
            int rgb = ref.tint() == Tint.NONE ? PieceNames.FACE_TINT : ref.tint();
            getParentModel().head.render(pose, buffers.getBuffer(RenderType.eyes(mask)), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | rgb);
        }
    }

    private void draw(PoseStack pose, MultiBufferSource buffers, int light, PieceRef ref, List<PieceModels.Mounted> mounts, boolean legless) {
        int rgb = ref.tint() == Tint.NONE ? PieceModels.defaultTint(ref.name()) : ref.tint();
        int lit = PieceModels.geometry(ref.name()).glow() ? 0xF000F0 : light;
        VertexConsumer buffer = null;
        for (PieceModels.Mounted m : mounts) {
            if (legless && m.attach().endsWith("_leg")) {
                continue;
            }
            pose.pushPose();
            try {
                m.on(getParentModel()).translateAndRotate(pose);
                if (buffer == null) {
                    buffer = buffers.getBuffer(RenderType.entityTranslucent(PieceModels.texture(ref.name())));
                }
                m.part().render(pose, buffer, lit, OverlayTexture.NO_OVERLAY, 0xFF000000 | rgb);
            } finally {
                pose.popPose();
            }
        }
    }
}

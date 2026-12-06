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
            for (PieceRef ref : entry.pieces()) {
                List<PieceModels.Mounted> mounts = models.get(ref.name());
                if (mounts != null) {
                    draw(pose, buffers, light, ref, mounts);
                }
            }
        });
    }

    private void draw(PoseStack pose, MultiBufferSource buffers, int light, PieceRef ref, List<PieceModels.Mounted> mounts) {
        int rgb = ref.tint() == Tint.NONE ? PieceModels.defaultTint(ref.name()) : ref.tint();
        int lit = PieceModels.geometry(ref.name()).glow() ? 0xF000F0 : light;
        VertexConsumer buffer = null;
        for (PieceModels.Mounted m : mounts) {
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

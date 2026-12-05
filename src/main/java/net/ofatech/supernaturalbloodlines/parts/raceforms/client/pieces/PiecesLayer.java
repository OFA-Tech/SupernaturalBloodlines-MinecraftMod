package net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.core.raceform.ShouldDraw;
import net.ofatech.supernaturalbloodlines.parts.raceforms.aside.DisguiseAside;
import net.ofatech.supernaturalbloodlines.parts.raceforms.aside.WerewolfAside;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * Wears the pieces of a player's family: horns, wings, tails, fur, scales, a halo. In true form it draws every piece the family's look names; in human form
 * only the pieces of a catch (a wolf's eyes, an orc's tusks). It gives way to Werewolves' and Vampirism's own drawing ({@link ShouldDraw}).
 */
public final class PiecesLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final Map<String, ModelPart> models;

    public PiecesLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, Map<String, ModelPart> models) {
        super(parent);
        this.models = models;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        FormView view = player.getData(RaceFormSaved.VIEW);
        if (view.equals(FormView.NONE) || player.isInvisible()) {
            return;
        }
        boolean trueForm = view.form() == Form.TRUE;
        if (!ShouldDraw.decide(false, WerewolfAside.transformed(player), DisguiseAside.active(player), trueForm, !trueForm)) {
            return;
        }
        LookAssets.of(view.family()).ifPresent(spec -> {
            for (String name : spec.pieces()) {
                if ((trueForm || PieceNames.CATCH.contains(name)) && models.containsKey(name)) {
                    draw(pose, buffers, light, name);
                }
            }
        });
    }

    private void draw(PoseStack pose, MultiBufferSource buffers, int light, String name) {
        pose.pushPose();
        try {
            ModelPart attach = PieceModels.attach(name) == PieceModels.Attach.HEAD ? getParentModel().head : getParentModel().body;
            attach.translateAndRotate(pose);
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(PieceModels.texture(name)));
            models.get(name).render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        } finally {
            pose.popPose();
        }
    }
}

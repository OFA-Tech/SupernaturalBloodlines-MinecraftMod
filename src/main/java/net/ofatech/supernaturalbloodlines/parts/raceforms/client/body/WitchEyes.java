package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.compat.skinlayers.SkinLayers3D;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.WitchFlare;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.VampireEyes;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;

/**
 * A pure witch's flare on her own eyes (owner 2026-12-14, {@link EyeMood#witchFlare}): her choice of a violet iris or white eyes, drawn as a pure vampire's glow is
 * ({@link VampireHead}): the mask lit like the skin, then again full bright, a step below a werewolf's rank glow.
 */
public final class WitchEyes {
    private WitchEyes() {
    }

    public static void draw(PlayerModel<AbstractClientPlayer> model, PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player) {
        WitchFlare flare = EyeMood.witchFlare(player).orElse(null);
        if (flare == null) {
            return;
        }
        ResourceLocation skin = player.getSkin().texture();
        FaceFit fit = player.getData(AppearanceSaved.FACE_FIT);
        FaceMap map = FaceMaps.of(skin).fitted(fit);
        boolean onHat = model.hat.visible && map.eyesOnOverlay();
        int none = VampireEyes.NO_RANK;
        VampireMasks.of(skin, flare.style(), fit, onHat, flare.iris(), none, VampireEyes.Layer.VAMPIRE_GLOW, none, none, flare.sclera()).ifPresent(mask -> {
            for (var part : SkinLayers3D.faceParts(model, onHat)) {
                part.render(pose, buffers.getBuffer(RenderType.entityTranslucent(mask)), light, OverlayTexture.NO_OVERLAY);
                part.render(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(mask)), 0xF000F0, OverlayTexture.NO_OVERLAY);
            }
        });
    }
}

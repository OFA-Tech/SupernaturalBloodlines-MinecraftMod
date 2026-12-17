package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Optional;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.client.EyeColorClient;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.WolfEyeColour;
import net.ofatech.supernaturalbloodlines.core.raceform.EyeLight;
import net.ofatech.supernaturalbloodlines.core.raceform.EyeStyle;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.VampireEyes;
import net.ofatech.supernaturalbloodlines.core.raceform.WolfEyePaint;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfTextures;

/**
 * A werewolf's glowing eyes, drawn by this mod instead of Werewolves' own eye layer and its particles. The colour is the rank's ({@link WolfEyeColour}: gold, red,
 * blue, a True Alpha red with a gold ring) painted into the eye pixels, drawn at full brightness on those pixels only. In a wolf form the pixels are Werewolves' own
 * eye texture of the chosen shape (the beast's and the survivalist's share it); in human form they are the eyes of the player's own skin, found by {@link FaceMaps}
 * and moved by Face fit. Ruling: a wolf form always glows; the human form glows while the wolf is angry (the Alpha Roar) or when Werewolves' glow option of the human
 * form is on, except for a hybrid kind, whose human-form eyes belong to its vampire side and whose wolf eyes show only while it is angry. Werewolves is only reached
 * by name ({@link WolfLook}), so a failure leaves Werewolves' own layer drawing.
 */
public final class WolfEyes {
    private WolfEyes() {
    }

    /** The colour of this player's wolf eyes now: their rank's. Empty with Werewolves absent or when they have no wolf side. */
    public static Optional<WolfEyeColour.Colour> colourOf(Player p) {
        if (!WolfLook.loaded() || !WolfLook.isWerewolf(p) && !VampireLook.isHybrid(p)) {
            return Optional.empty();
        }
        return Optional.of(WolfEyeColour.of(BloodlineAccess.get(p).wolf()));
    }

    /**
     * Werewolves' eye layer for a player in a wolf form: draws the painted eyes on the model it is drawing and says so, so the mixin cancels the layer. False (and
     * nothing drawn) when anything about it is not as expected: Werewolves then draws its own.
     */
    public static boolean drawForm(EntityModel<?> model, PoseStack pose, MultiBufferSource buffers, int light, Player player) {
        try {
            Optional<String> form = WolfLook.current(player);
            Optional<WolfEyeColour.Colour> colour = colourOf(player);
            if (form.isEmpty() || colour.isEmpty() || "HUMAN".equals(form.get())) {
                return false;
            }
            int type = WolfLook.read(player, form.get()).map(LookPreset.Wolf::eye).orElse(0);
            Optional<ResourceLocation> core = WolfTextures.eyes(type, colour.get(), WolfEyePaint.Part.CORE);
            if (core.isEmpty()) {
                return false;
            }
            // only the lit centre glows; the darker pixels round it are drawn lit like the fur (translucent: a cut-out on the fur's own faces is lost under Iris shaders)
            WolfTextures.eyes(type, colour.get(), WolfEyePaint.Part.RIM).ifPresent(rim -> model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(rim)), light,
                    OverlayTexture.NO_OVERLAY, -1));
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(core.get())), 0xF000F0, OverlayTexture.NO_OVERLAY, -1);
            return true;
        } catch (RuntimeException | LinkageError e) {
            SupernaturalBloodlines.LOGGER.warn("Werewolves: the painted eyes could not be drawn ({}); Werewolves draws its own", e.toString());
            return false;
        }
    }

    /** Whether the eyes of this player glow in human form right now. */
    public static boolean glowsInHuman(Player p) {
        if (EyeColorClient.angry(p)) {
            return true;
        }
        return !VampireLook.isHybrid(p) && WolfLook.read(p, "HUMAN").map(LookPreset.Wolf::glowing).orElse(false);
    }

    /**
     * The eyes of a pure werewolf on a player head, in Race form or Werewolves' Human form.
     * A hybrid kind's player-head eyes are drawn by {@link VampireHead}.
     */
    public static void drawHuman(PlayerModel<AbstractClientPlayer> model, PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player) {
        Optional<WolfEyeColour.Colour> colour = colourOf(player);
        if (colour.isEmpty() || VampireLook.isHybrid(player) || EyeColorClient.inWerewolfForm(player) || VampireHead.drawsEyes(player)) {
            return;
        }
        SlotChoice pick = EyeMood.picks(player);
        boolean glow = glowsInHuman(player);
        boolean flaring = EyeMood.ranked(player);
        // Untouched Race form saves keep their race's eyes until a glow, flare or eye pick applies.
        if (pick.isDefault() && !glow && !flaring && WolfLook.current(player).isEmpty()) {
            return;
        }
        var eyes = EyeLight.wolfFace(pick, glow, flaring, FormLooks.eyeThumbnail(player.getUUID()).isPresent());
        if (eyes.isEmpty()) {
            return;
        }
        EyeLight.Eyes mood = eyes.get();
        boolean rankGlow = EyeLight.rankGlow(EyeLight.Kind.WOLF, mood);
        int lit = mood.glow() && !rankGlow ? 0xF000F0 : light;
        if (mood.iris() == -1 && mood.sclera() < 0 && !rankGlow) {
            paintOn(model, pose, buffers, player.getSkin().texture(), player.getData(AppearanceSaved.FACE_FIT), colour.get(), lit);
            return;
        }
        ResourceLocation skin = player.getSkin().texture();
        FaceFit fit = player.getData(AppearanceSaved.FACE_FIT);
        FaceMap map = FaceMaps.of(skin).fitted(fit);
        boolean onHat = model.hat.visible && map.eyesOnOverlay();
        int core = mood.iris() >= 0 ? mood.iris() : colour.get().core();
        int none = VampireEyes.NO_RANK;
        int iris = EyeStyle.IRIS.store(false);
        VampireEyes.Layer layer = rankGlow || mood.iris() == SlotChoice.SKIN_COLOUR ? VampireEyes.Layer.FLAT : VampireEyes.Layer.ALL;
        // the head, or the hat when it covers the eyes; both when Skin Layers 3D's voxels are on the hat (VampireMasks carries the paint on both)
        java.util.List<ModelPart> parts = net.ofatech.supernaturalbloodlines.compat.skinlayers.SkinLayers3D.faceParts(model, onHat);
        VampireMasks.of(skin, iris, fit, onHat, core, none, layer, none, none, mood.sclera())
                .ifPresent(mask -> parts.forEach(part -> part.render(pose, buffers.getBuffer(lit == 0xF000F0 ? RenderType.entityTranslucentEmissive(mask) : RenderType.entityTranslucent(mask)),
                        lit, OverlayTexture.NO_OVERLAY)));
        if (rankGlow) {
            VampireMasks.of(skin, iris, fit, onHat, core, none, VampireEyes.Layer.BRIGHT, none, none)
                    .ifPresent(bright -> parts.forEach(part -> part.render(pose, buffers.getBuffer(RenderType.eyes(bright)), 0xF000F0, OverlayTexture.NO_OVERLAY)));
        }
    }

    /** The colour on the eyes of this skin, on the head or on the hat when it covers them, lit at {@code light} (full bright is 0xF000F0). */
    public static void paintOn(PlayerModel<?> model, PoseStack pose, MultiBufferSource buffers, ResourceLocation skin, FaceFit fit, WolfEyeColour.Colour colour, int light) {
        FaceMap map = FaceMaps.of(skin).fitted(fit);
        boolean onHat = model.hat.visible && map.eyesOnOverlay();
        Optional<ResourceLocation> mask = WolfTextures.skinEyes(skin, map, onHat, colour, SkinPixels.forShell(skin));
        if (mask.isPresent()) {
            RenderType type = light == 0xF000F0 ? RenderType.entityTranslucentEmissive(mask.get()) : RenderType.entityTranslucent(mask.get());
            // both the head and the hat when Skin Layers 3D's voxels are on the hat (the mask carries the eyes on both)
            for (ModelPart part : net.ofatech.supernaturalbloodlines.compat.skinlayers.SkinLayers3D.faceParts(model, onHat)) {
                part.render(pose, buffers.getBuffer(type), light, OverlayTexture.NO_OVERLAY);
            }
        }
    }
}

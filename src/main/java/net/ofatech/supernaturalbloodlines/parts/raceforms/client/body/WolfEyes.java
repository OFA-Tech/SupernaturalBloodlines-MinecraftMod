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
import net.ofatech.supernaturalbloodlines.core.appearance.WolfEyeColour;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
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
        if (!WolfLook.loaded() || WolfLook.current(p).isEmpty() && !VampireLook.isHybrid(p)) {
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
     * The rank's eyes on the head of a player in Werewolves' human form: always coloured, full bright only while they glow ({@link #glowsInHuman}), otherwise lit like the
     * skin. A hybrid kind's human-form eyes are drawn by {@link VampireHead} (its vampire side), which follows the same rule.
     */
    public static void drawHuman(PlayerModel<AbstractClientPlayer> model, PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player) {
        Optional<WolfEyeColour.Colour> colour = colourOf(player);
        if (colour.isEmpty() || VampireLook.isHybrid(player) || FormLooks.eyeThumbnail(player.getUUID()).filter(c -> !net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.supernatural(c)).isPresent()
                || WolfLook.current(player).filter("HUMAN"::equals).isEmpty()) {
            return;
        }
        if (!EyeMood.ranked(player) && EyeMood.picks(player).pieces().map(l -> l.contains(net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.NATURAL)).orElse(false)
                && EyeMood.picks(player).tint() == net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.RANK && !VampireHead.drawsEyes(player)) {
            // calm on the Natural tile with the Rank swatch (#1925): the skin's own eyes in the picked colours, drawn by the piece; without it the rank iris is drawn below
            return;
        }
        net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Eyes mood = EyeMood.eyes(player, glowsInHuman(player));
        // angry, transformed or flaring (#1883): the rank iris glows at the rank's brightness, as a hybrid kind's: the eyes lit like the skin, the rank colour added full
        // bright over the iris (an emissive draw alone is still shaded by the face's light, a dull ochre)
        boolean rankGlow = net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.rankGlow(net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Kind.WOLF, mood);
        int lit = mood.glow() && !rankGlow ? 0xF000F0 : light;
        if (mood.iris() < 0 && mood.sclera() < 0 && !rankGlow) {
            // the Rank swatch, the default: the rank's colour on the iris, as before
            paintOn(model, pose, buffers, player.getSkin().texture(), player.getData(AppearanceSaved.FACE_FIT), colour.get(), lit);
            return;
        }
        // calm with picks (owner 2026-12-13): the skin's own eyes with the chosen iris (or the rank's) and the chosen sclera
        ResourceLocation skin = player.getSkin().texture();
        FaceFit fit = player.getData(AppearanceSaved.FACE_FIT);
        FaceMap map = FaceMaps.of(skin).fitted(fit);
        boolean onHat = model.hat.visible && map.eyesOnOverlay();
        int core = mood.iris() >= 0 ? mood.iris() : colour.get().core();
        var none = net.ofatech.supernaturalbloodlines.core.raceform.VampireEyes.NO_RANK;
        int iris = net.ofatech.supernaturalbloodlines.core.raceform.EyeStyle.IRIS.store(false);
        var layer = rankGlow ? net.ofatech.supernaturalbloodlines.core.raceform.VampireEyes.Layer.FLAT : net.ofatech.supernaturalbloodlines.core.raceform.VampireEyes.Layer.ALL;
        // the head, or the hat when it covers the eyes; both when Skin Layers 3D's voxels are on the hat (VampireMasks carries the paint on both)
        java.util.List<ModelPart> parts = net.ofatech.supernaturalbloodlines.compat.skinlayers.SkinLayers3D.faceParts(model, onHat);
        // Vampirism's own eye draw paints eyes here: ours would be lost under it, and a pure vampire's flare already glows a step below the rank's
        if (VampireHead.drawsEyes(player) && !rankGlow) {
            return;
        }
        VampireMasks.of(skin, iris, fit, onHat, core, none, layer, none, none, mood.sclera())
                .ifPresent(mask -> parts.forEach(part -> part.render(pose, buffers.getBuffer(lit == 0xF000F0 ? RenderType.entityTranslucentEmissive(mask) : RenderType.entityTranslucent(mask)),
                        lit, OverlayTexture.NO_OVERLAY)));
        // a calm, chosen iris on a rank iris (owner 2026-12-17): a Custom colour shows with the full bright rank iris over it
        if (rankGlow && mood.iris() >= 0) {
            VampireMasks.of(skin, iris, fit, onHat, colour.get().core(), colour.get().rim(), net.ofatech.supernaturalbloodlines.core.raceform.VampireEyes.Layer.BRIGHT, none, none)
                    .ifPresent(bright -> parts.forEach(part -> part.render(pose, buffers.getBuffer(RenderType.eyes(bright)), 0xF000F0, OverlayTexture.NO_OVERLAY)));
        } else if (rankGlow) {
            VampireMasks.of(skin, iris, fit, onHat, core, none, net.ofatech.supernaturalbloodlines.core.raceform.VampireEyes.Layer.BRIGHT, none, none)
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

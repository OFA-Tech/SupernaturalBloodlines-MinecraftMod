package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.teamlapen.werewolves.api.entities.werewolf.WerewolfForm;
import de.teamlapen.werewolves.client.core.ModModelRender;
import de.teamlapen.werewolves.client.model.WerewolfBaseModel;
import de.teamlapen.werewolves.client.model.WerewolfBeastModel;
import de.teamlapen.werewolves.client.model.WerewolfEarsModel;
import de.teamlapen.werewolves.client.model.WerewolfSurvivalistModel;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.WolfEyeColour;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.WolfEyePaint;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfTextures;
import org.joml.Quaternionf;

/**
 * A Werewolves form drawn from Werewolves' own models and textures: the beast and the survivalist as the wolf the mod draws (body, then the eye overlay, glowing or not),
 * the human form as the player's own body wearing the ears and claws. Nothing is read from the player's Werewolves data, so the gallery can show any skin or eye type of
 * any form, and for a player who is not in the form (or not a werewolf at all). Only used when Werewolves is installed; a model that cannot be built ends in one warning
 * and {@link #draw} says no, so the tile falls back to its label.
 */
public final class WolfPreview {
    private static final int LIGHT = net.ofatech.supernaturalbloodlines.parts.supernatural.client.studio.PreviewPane.DUSK;
    private static final float HUMAN_HEIGHT = 1.8f;
    private static final float WOLF_MODEL_HEIGHT = 2.0f;
    private static final float SURVIVALIST_HEIGHT = 1.3f;

    private static EntityModelSet baked;
    private static boolean failed;
    private static WerewolfBeastModel<LivingEntity> beast;
    private static WerewolfSurvivalistModel<LivingEntity> survivalist;
    private static PlayerModel<LivingEntity> human;
    private static PlayerModel<LivingEntity> humanSlim;
    private static WerewolfEarsModel<LivingEntity> ears;
    private static WerewolfEarsModel<LivingEntity> earsSlim;
    private static List<ResourceLocation> beastSkins = List.of();
    private static List<ResourceLocation> survivalSkins = List.of();
    private static List<ResourceLocation> earSkins = List.of();

    private WolfPreview() {
    }

    /** Builds the models once per model set (a resource reload makes a new one). */
    private static synchronized boolean ready() {
        EntityModelSet set = Minecraft.getInstance().getEntityModels();
        if (set == baked) {
            return !failed;
        }
        baked = set;
        failed = false;
        try {
            beast = new WerewolfBeastModel<>(set.bakeLayer(ModModelRender.WEREWOLF_BEAST));
            survivalist = new WerewolfSurvivalistModel<>(set.bakeLayer(ModModelRender.WEREWOLF_SURVIVALIST));
            human = new PlayerModel<>(set.bakeLayer(ModelLayers.PLAYER), false);
            humanSlim = new PlayerModel<>(set.bakeLayer(ModelLayers.PLAYER_SLIM), true);
            ears = new WerewolfEarsModel<>(set.bakeLayer(ModModelRender.EARS_CLAWS));
            earsSlim = new WerewolfEarsModel<>(set.bakeLayer(ModModelRender.EARS_CLAWS_SLIM));
            beastSkins = WerewolfBeastModel.getBeastTextures();
            survivalSkins = WerewolfSurvivalistModel.getSurvivalTextures();
            earSkins = WerewolfEarsModel.getHumanTextures();
            if (beastSkins.isEmpty() || survivalSkins.isEmpty() || earSkins.isEmpty()) {
                throw new IllegalStateException("Werewolves has no skin textures");
            }
        } catch (RuntimeException | LinkageError e) {
            failed = true;
            SupernaturalBloodlines.LOGGER.warn("Appearance gallery: Werewolves' models are not as expected ({}); the wolf tiles show their names only", e.toString());
        }
        return !failed;
    }

    /** The height in blocks of the form as drawn: the human 1.8, the beast as Werewolves sizes it, the survivalist as its hunched model stands (its hitbox says 1.1). */
    public static float height(String form) {
        return switch (form) {
            case "HUMAN" -> HUMAN_HEIGHT;
            case "SURVIVALIST" -> SURVIVALIST_HEIGHT;
            default -> size(form).map(EntityDimensions::height).orElse(WOLF_MODEL_HEIGHT);
        };
    }

    public static float width(String form) {
        return size(form).map(EntityDimensions::width).orElse(0.6f);
    }

    private static java.util.Optional<EntityDimensions> size(String form) {
        WerewolfForm f = switch (form) {
            case "BEAST" -> WerewolfForm.BEAST;
            case "SURVIVALIST" -> WerewolfForm.SURVIVALIST;
            default -> null;
        };
        return f == null ? java.util.Optional.empty() : f.getSize(Pose.STANDING);
    }

    /**
     * The form wearing {@code look}, its feet at ({@code footX}, {@code footY}) at {@code scale} pixels a block, turned by {@code yaw}, cut at the box. A wolf form always
     * has its eyes lit in the player's rank colour; the human form has them {@code humanEyes} or not. False when the models could not be built (nothing is drawn).
     */
    public static boolean draw(GuiGraphics g, AbstractClientPlayer p, String form, LookPreset.Wolf look, int fur, boolean humanEyes, int x0, int y0, int x1, int y1, int footX, int footY,
            int scale, float yaw) {
        if (!ready()) {
            return false;
        }
        g.enableScissor(x0, y0, x1, y1);
        PoseStack ps = g.pose();
        ps.pushPose();
        try {
            // the same placement as an entity in a screen: feet at the point, the block as big as the scale, upright, turned by the dragged angle
            ps.translate((double) footX, (double) footY, 50.0);
            ps.scale(scale, scale, -scale);
            ps.mulPose(new Quaternionf().rotateZ((float) Math.PI));
            ps.mulPose(Axis.YP.rotationDegrees(-yaw));
            ps.scale(-1.0F, -1.0F, 1.0F);
            boolean person = "HUMAN".equals(form);
            if (person) {
                ps.scale(0.9375F, 0.9375F, 0.9375F);
            }
            ps.translate(0.0F, -1.501F, 0.0F);
            com.mojang.blaze3d.platform.Lighting.setupForEntityInInventory();
            RenderSystem.runAsFancy(() -> {
                if (person) {
                    drawHuman(g, ps, p, look, fur, humanEyes);
                } else {
                    drawWolf(g, ps, p, "BEAST".equals(form) ? beast : survivalist, "BEAST".equals(form) ? beastSkins : survivalSkins, look, fur, form);
                }
            });
            g.flush();
        } finally {
            com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
            ps.popPose();
            g.disableScissor();
        }
        return true;
    }

    private static void drawWolf(GuiGraphics g, PoseStack ps, AbstractClientPlayer p, WerewolfBaseModel<LivingEntity> model, List<ResourceLocation> skins, LookPreset.Wolf look, int fur, String form) {
        model.young = false;
        model.setupAnim(p, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        // a chosen fur colour is the recoloured pattern; with none, the numbered skin Werewolves keeps
        ResourceLocation skin = (fur >= 0 ? WolfTextures.fur(form, fur) : java.util.Optional.<ResourceLocation>empty()).orElseGet(() -> skins.get(Math.floorMod(look.skin(), skins.size())));
        VertexConsumer body = g.bufferSource().getBuffer(RenderType.entityCutoutNoCull(skin));
        model.renderToBuffer(ps, body, LIGHT, OverlayTexture.NO_OVERLAY, -1);
        // the eyes are Werewolves' pixels of the chosen shape in the rank's colour, full bright, as the world draws them
        // the eyes are Werewolves' pixels of the chosen shape in the rank's colour: the lit centre glows full bright, the darker pixels round it are lit like the fur
        WolfEyeColour.Colour rank = WolfEyeColour.of(BloodlineAccess.get(p).wolf());
        WolfTextures.eyes(look.eye(), rank, WolfEyePaint.Part.RIM).ifPresent(eye -> model.renderToBuffer(ps, g.bufferSource().getBuffer(RenderType.entityCutoutNoCull(eye)), LIGHT,
                OverlayTexture.NO_OVERLAY, -1));
        WolfTextures.eyes(look.eye(), rank, WolfEyePaint.Part.CORE).ifPresent(eye -> model.renderToBuffer(ps, g.bufferSource().getBuffer(RenderType.entityTranslucentEmissive(eye)),
                15728880, OverlayTexture.NO_OVERLAY, -1));
    }

    private static void drawHuman(GuiGraphics g, PoseStack ps, AbstractClientPlayer p, LookPreset.Wolf look, int fur, boolean eyes) {
        PlayerSkin skin = p.getSkin();
        boolean slim = skin.model() == PlayerSkin.Model.SLIM;
        PlayerModel<LivingEntity> body = slim ? humanSlim : human;
        WerewolfEarsModel<LivingEntity> claws = slim ? earsSlim : ears;
        body.young = false;
        body.setupAnim(p, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        body.renderToBuffer(ps, g.bufferSource().getBuffer(RenderType.entityTranslucent(skin.texture())), LIGHT, OverlayTexture.NO_OVERLAY, -1);
        if (eyes) {
            // the rank's colour on the eyes of the player's own skin, found as in the world (Face fit included)
            FaceMap map = StudioHooks.fittedFaceOf(p.getUUID(), p.getData(AppearanceSaved.FACE_FIT)).orElse(FaceMap.STEVE);
            boolean onHat = body.hat.visible && map.eyesOnOverlay();
            WolfTextures.skinEyes(skin.texture(), map, onHat, WolfEyeColour.of(BloodlineAccess.get(p).wolf())).ifPresent(mask -> (onHat ? body.hat : body.head)
                    .render(ps, g.bufferSource().getBuffer(RenderType.entityTranslucentEmissive(mask)), LIGHT, OverlayTexture.NO_OVERLAY));
        }
        // the human form is drawn by us in the world (our ears and claws on the player's bones): the preview shows the same
        if (net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.WolfHumanDraw.drawPreview(ps, g.bufferSource(), LIGHT, p, body, look.skin(), fur)) {
            return;
        }
        body.copyPropertiesTo(claws);
        ResourceLocation overlay = (fur >= 0 ? WolfTextures.fur("HUMAN", fur) : java.util.Optional.<ResourceLocation>empty()).orElseGet(() -> earSkins.get(Math.floorMod(look.skin(), earSkins.size())));
        claws.renderToBuffer(ps, g.bufferSource().getBuffer(RenderType.entityCutoutNoCull(overlay)), LIGHT, OverlayTexture.NO_OVERLAY, -1);
    }
}

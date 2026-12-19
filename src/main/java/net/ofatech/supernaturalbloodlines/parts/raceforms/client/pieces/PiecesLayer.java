package net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.compat.skinlayers.SkinLayers3D;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.raceform.ArmFit;
import net.ofatech.supernaturalbloodlines.core.raceform.EyeLight;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMask;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceOffsets;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.core.raceform.SkinBase;
import net.ofatech.supernaturalbloodlines.core.raceform.SkinShell;
import net.ofatech.supernaturalbloodlines.core.raceform.Tint;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FaceMaps;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FaceMasks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.FormLooks;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.HairPaint;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.SkinPixels;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.VampireHead;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.WolfEyes;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.PieceRef;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfTextures;

/**
 * Wears the pieces of a player's race: horns, wings, tails, overlays, a halo. Which pieces is worked out every ten ticks by {@link FormLooks} (true form: the
 * race's own when no creature or body of ours stands in; human form: the catches of a wolf's eyes or an orc's tusks; a human-like race: the marks it always has),
 * and that already gives way to Werewolves', Vampirism's Disguise and Mimicry. Every piece that sits on the face or on an arm follows the skin it is on: face
 * marks are painted at the skin's own eyes ({@link FaceMasks}), head pieces move to its eye and mouth rows and over its hat hair, and a piece worn on an arm is
 * fitted to slim arms.
 */
public final class PiecesLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final Map<String, List<PieceModels.Mounted>> models;
    private final boolean slim;

    public PiecesLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, Map<String, List<PieceModels.Mounted>> models, boolean slim) {
        super(parent);
        this.models = models;
        this.slim = slim;
        if (slim) {
            slimLayer = this;
        } else {
            wideLayer = this;
        }
    }

    /**
     * A piece's texture. Werewolves' own ears and claws are drawn with Werewolves' own texture of the player's preset ({@code wolfSkin}, or the player's when below 0),
     * read from Werewolves at run time, so the default is the exact original; a Custom colour is laid on its grey ramp in {@link #draw}.
     */
    private static ResourceLocation textureOf(String name, AbstractClientPlayer player, int wolfSkin) {
        if (net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces.ORIGINALS.contains(name)) {
            return net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.WolfHumanDraw.originalTexture(wolfSkin >= 0 ? wolfSkin
                    : net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.WolfHumanDraw.skinOf(player)).orElseGet(() -> PieceModels.texture(name));
        }
        return WolfTextures.piece(name, PieceModels.texture(name));
    }

    private static PiecesLayer wideLayer;
    private static PiecesLayer slimLayer;

    /** A model other than the renderer's that a draw is for (a gallery preview's own player model); null: the renderer's. */
    private PlayerModel<AbstractClientPlayer> previewModel;

    private PlayerModel<AbstractClientPlayer> model() {
        return previewModel != null ? previewModel : getParentModel();
    }

    /**
     * These pieces on a model of the caller's (already posed and placed, a preview's), as the world draws them on the player. False when the race forms client has made no
     * layer (the caller then draws its own).
     */
    @SuppressWarnings("unchecked")
    public static boolean drawOn(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, PlayerModel<?> model, List<PieceRef> pieces,
                                 FormChoices choices, int wolfSkin) {
        PiecesLayer layer = player.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM ? slimLayer : wideLayer;
        if (layer == null) {
            return false;
        }
        layer.previewModel = (PlayerModel<AbstractClientPlayer>) model;
        try {
            ResourceLocation skin = player.getSkin().texture();
            FaceFit fit = player.getData(AppearanceSaved.FACE_FIT);
            FaceOffsets offsets = FaceOffsets.of(FaceMaps.of(skin).fitted(fit));
            for (PieceRef piece : pieces) {
                PieceRef ref = PieceNames.SKIN_TONED.contains(piece.name()) && piece.tint() == Tint.NONE
                        ? new PieceRef(piece.name(), FaceMaps.of(skin).skin() & 0xFFFFFF) : piece;
                List<PieceModels.Mounted> mounts = layer.models.get(ref.name());
                if (mounts != null) {
                    layer.draw(pose, buffers, light, ref, mounts, false, () -> offsets, choices,
                            textureOf(ref.name(), player, wolfSkin), false, skin, null);
                }
            }
        } finally {
            layer.previewModel = null;
        }
        return true;
    }

    /**
     * The pieces worn on one arm, for the first-person arm (the event's pose stack, the arm already posed the vanilla way): only that arm's mounts, so the other arm's claws
     * are not drawn floating in front of the camera.
     */
    public static void drawArm(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, boolean right) {
        PiecesLayer layer = player.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM ? slimLayer : wideLayer;
        if (layer == null || player.isInvisible()) {
            return;
        }
        String attach = right ? "right_arm" : "left_arm";
        ResourceLocation skin = player.getSkin().texture();
        FormLooks.of(player.getUUID()).ifPresent(entry -> {
            for (PieceRef ref : entry.pieces()) {
                if (!net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces.ALL.contains(ref.name())) {
                    continue;
                }
                List<PieceModels.Mounted> mounts = layer.models.get(ref.name());
                if (mounts != null && mounts.stream().anyMatch(m -> m.attach().equals(attach))) {
                    layer.draw(pose, buffers, light, ref, mounts, false, () -> FaceOffsets.NONE, entry.choices(), textureOf(ref.name(), player, -1), false, skin,
                            attach);
                }
            }
        });
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        VampireHead.draw(getParentModel(), pose, buffers, light, player);
        WolfEyes.drawHuman(getParentModel(), pose, buffers, light, player);
        net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.WitchEyes.draw(getParentModel(), pose, buffers, light, player);
        boolean witchFlare = net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.EyeMood.witchFlare(player).isPresent();
        HairPaint.draw(getParentModel(), pose, buffers, light, player);
        FormLooks.forRender(player).ifPresent(entry -> {
            boolean legless = PieceNames.replacesLegs(entry.pieces().stream().map(PieceRef::name).toList());
            ResourceLocation skin = player.getSkin().texture();
            FaceFit fit = player.getData(AppearanceSaved.FACE_FIT);
            FaceOffsets[] offsets = new FaceOffsets[1];
            Supplier<FaceOffsets> where = () -> {
                if (offsets[0] == null) {
                    offsets[0] = FaceOffsets.of(FaceMaps.of(skin).fitted(fit));
                }
                return offsets[0];
            };
            boolean[] bases = SkinBase.bases(entry.pieces().stream().map(PieceRef::name).toList());
            int at = -1;
            for (PieceRef listed : entry.pieces()) {
                at++;
                PieceRef ref = PieceNames.SKIN_TONED.contains(listed.name()) && listed.tint() == Tint.NONE
                        ? new PieceRef(listed.name(), FaceMaps.of(skin).skin() & 0xFFFFFF) : listed;
                if (ref.tint() == Tint.NONE && ref.name().startsWith("dwarf_beard_")) {
                    ref = new PieceRef(ref.name(), HairPaint.colourOf(player).orElseGet(() -> HairPaint.natural(skin, fit)));
                }
                // the Dragonewt's human-form fins and skirt are its scales: the Scales colour the player chose for the draconic body, else the piece's own purple
                if (ref.tint() == Tint.NONE && PieceNames.SCALED_BY_CHOICE.contains(ref.name())) {
                    int scales = player.getData(AppearanceSaved.LOOKS).of(net.ofatech.supernaturalbloodlines.core.raceform.Form.TRUE).of(net.ofatech.supernaturalbloodlines.core.appearance.Slot.SCALES).tint();
                    if (scales >= 0) {
                        ref = new PieceRef(ref.name(), scales & 0xFFFFFF);
                    }
                }
                if (PieceNames.FACE.contains(ref.name())) {
                    // a werewolf-like whose eyes take the rank's colour now (angry, transformed, flaring), or a flaring witch: an eye colour mark would paint over them
                    // a pure vampire's flare (the Glow (flare) box too) is its own eyes glowing, drawn by VampireHead: Natural's flat paint steps aside; other shapes stay
                    boolean vampireNatural = ref.name().equals(net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.NATURAL)
                            && net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.EyeMood.vampireOut(player);
                    if (!vampireNatural && !(EyeLight.colourMark(ref.name()) && (witchFlare || net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.EyeMood.ranked(player)))) {
                        drawFace(pose, buffers, light, ref, skin, fit, player, entry.choices());
                    }
                    continue;
                }
                List<PieceModels.Mounted> mounts = models.get(ref.name());
                if (mounts != null) {
                    if (bases[at]) {
                        draw(pose, buffers, light, ref, mounts, legless, where, entry.choices(), SKIN_BASE, true, skin, null);
                    }
                    draw(pose, buffers, light, ref, mounts, legless, where, entry.choices(), textureOf(ref.name(), player, -1), false, skin, null);
                }
            }
        });
    }

    /**
     * A face piece is the player's own head drawn once more with a mask as its texture: the same cubes through the same transform, so it lies on the face plane and
     * moves with the head wherever an animation or another mod has put it. The mask is made for this skin ({@link FaceMasks}): its marks sit on the skin's own eyes,
     * on the hat layer when that layer covers them. A glowing mark ({@link PieceNames#FACE_GLOW}) uses the additive "eyes" render type (what a spider's glowing
     * eyes use), where the dark of the mask adds nothing; a painted one ({@link PieceNames#FACE_PAINTED}, the kakugan's black eyes and the veins) is first drawn
     * over the skin as it is, lit like the skin.
     */
    private void drawFace(PoseStack pose, MultiBufferSource buffers, int light, PieceRef ref, ResourceLocation skin, FaceFit fit, AbstractClientPlayer player,
                          net.ofatech.supernaturalbloodlines.core.appearance.FormChoices choices) {
        if (ref.name().equals(net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.FLARE)) {
            // the Glow (flare) box paints nothing itself: it is the flare's look, drawn by the eye draws (EyeMood)
            return;
        }
        if (FaceMask.oddEyes(ref.name()) != null && VampireHead.drawsEyes(player)) {
            // odd eyes on a vampire are drawn by the Vampirism eye draw, in the style and glow the player chose, so the two never fight over the same pixels
            return;
        }
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        boolean overlay = model.hat.visible && FaceMaps.of(skin).eyesOnOverlay();
        var made = FaceMasks.of(skin, ref.name(), fit, overlay);
        ResourceLocation mask = made.orElseGet(() -> WolfTextures.piece(ref.name(), PieceModels.texture(ref.name())));
        // the Eyes slot's iris and sclera colours (owner 2026-12-13): the piece's mask with its iris and sclera pixels in them
        net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice eyes = choices.of(net.ofatech.supernaturalbloodlines.core.appearance.Slot.EYES);
        boolean eyePiece = EyeLight.colourMark(ref.name());
        int iris = eyePiece ? faceEyeColour(eyes.tint()) : Tint.NONE;
        int sclera = eyePiece ? faceEyeColour(eyes.sclera()) : Tint.NONE;
        boolean glow = PieceNames.FACE_GLOW.contains(ref.name())
                && (!eyePiece || !net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook.isHybrid(player)
                        || VampireHead.look(player).map(VampireHead.Look::glowing).orElse(false));
        if (iris != Tint.NONE || sclera != Tint.NONE) {
            int keep = PieceNames.FACE_TINTED.contains(ref.name()) ? ref.tint() != Tint.NONE && !Tint.custom(ref.tint()) ? ref.tint() : PieceNames.faceTint(ref.name()) : Tint.NONE;
            var coloured = FaceMasks.of(skin, ref.name(), fit, overlay, iris, sclera, keep);
            if (coloured.isPresent()) {
                // the head, or the hat when it covers the eyes; both when Skin Layers 3D's voxels are on the hat (the mask carries its paint on both)
                for (ModelPart on : SkinLayers3D.faceParts(model, overlay)) {
                    on.render(pose, buffers.getBuffer(RenderType.entityTranslucent(coloured.get())), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
                    if (iris != net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.SKIN_COLOUR && glow) {
                        on.render(pose, buffers.getBuffer(RenderType.eyes(coloured.get())), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
                    }
                }
                return;
            }
        }
        // the head, or the hat when the hat covers the eyes; both when Skin Layers 3D's voxels are on the hat (the mask carries its paint on both). A default mask
        // (no skin-made one) is Steve's placeholder, on the head only
        List<ModelPart> faces = made.isPresent() ? SkinLayers3D.faceParts(model, overlay) : List.of(model.head);
        for (ModelPart face : faces) {
            if (PieceNames.FACE_PAINTED.contains(ref.name())) {
                face.render(pose, buffers.getBuffer(RenderType.entityTranslucent(mask)), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
            }
            if (PieceNames.FACE_TINTED.contains(ref.name())) {
                // a grey mark: the tint (the player's, else the piece's own) is its colour
                int tint = ref.tint() != Tint.NONE ? Tint.rgb(ref.tint()) : PieceNames.faceTint(ref.name());
                face.render(pose, buffers.getBuffer(RenderType.entityTranslucent(mask)), light, OverlayTexture.NO_OVERLAY, 0xFF000000 | tint);
            }
            if (glow) {
                int rgb = ref.tint() != Tint.NONE ? Tint.rgb(ref.tint()) : PieceNames.FACE_GLOW_OWN_COLOUR.contains(ref.name()) ? 0xFFFFFF : PieceNames.faceTint(ref.name());
                face.render(pose, buffers.getBuffer(RenderType.eyes(mask)), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | rgb);
            }
        }
    }

    private static int faceEyeColour(int value) {
        return net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.isCustom(value) ? value & 0xFFFFFF
                : value == net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.SKIN_COLOUR ? value : Tint.NONE;
    }

    /** A plain white texture: the solid layer under a see-through skin piece ({@link SkinBase}). */
    private static final ResourceLocation SKIN_BASE = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/entity/race_forms/skin_base.png");

    /** How dark the solid layer under a skin piece is against the piece, so the pattern on it still reads. */
    private static final float BASE_DARKNESS = 0.55f;

    private void draw(PoseStack pose, MultiBufferSource buffers, int light, PieceRef ref, List<PieceModels.Mounted> mounts, boolean legless, Supplier<FaceOffsets> where,
                      FormChoices choices, ResourceLocation texture, boolean solid, ResourceLocation skin, String only) {
        String name = ref.name();
        SlotChoice slotFit = SlotCatalog.slotOf(name).map(choices::of).orElse(SlotChoice.DEFAULT);
        int tint = ref.tint();
        if (net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces.ORIGINALS.contains(name)) {
            if (texture.getNamespace().equals("werewolves") && Tint.custom(tint)) {
                var fur = WolfTextures.fur("HUMAN", Tint.rgb(tint));
                if (fur.isPresent()) {
                    texture = fur.orElseThrow();
                    tint = 0xFFFFFF;
                }
            } else if (tint == Tint.NONE && texture.equals(PieceModels.texture(name))) {
                tint = name.equals(net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces.EARS) ? 0x301A10 : 0x131519;
            }
        }
        if (Tint.custom(tint)) {
            // a Custom colour is drawn on the piece's grey ramp, not multiplied over its own colours
            texture = WolfTextures.grey(texture);
        }
        int rgb = tint == Tint.NONE ? PieceModels.defaultTint(name) : Tint.rgb(tint);
        if (solid) {
            rgb = (Math.round(((rgb >> 16) & 0xFF) * BASE_DARKNESS) << 16) | (Math.round(((rgb >> 8) & 0xFF) * BASE_DARKNESS) << 8) | Math.round((rgb & 0xFF) * BASE_DARKNESS);
        }
        int lit = PieceModels.geometry(name).glow() ? 0xF000F0 : light;
        VertexConsumer buffer = null;
        // Skin Layers 3D: a skin piece over a part whose outer layer has voxels is drawn just over the skin and onto the voxels, so they stand out of it as the skin's
        // own do; any other piece standing on voxels is moved out by the shell, so it is not buried in it
        Geometry geometry = PieceModels.geometry(name);
        boolean skinPiece = SlotCatalog.slotOf(name).filter(net.ofatech.supernaturalbloodlines.core.appearance.Slot.SKIN::equals).isPresent();
        boolean voxelsDrawn = false;
        List<Object[]> moved = new java.util.ArrayList<>();
        for (int i = 0; i < mounts.size(); i++) {
            PieceModels.Mounted m = mounts.get(i);
            if (legless && m.attach().endsWith("_leg") || only != null && !only.equals(m.attach())) {
                continue;
            }
            Geometry.Mount gm = i < geometry.mounts().size() ? geometry.mounts().get(i) : null;
            boolean shell = gm != null && SkinLayers3D.hasShell(SkinLayers3D.outerPart(model(), m.attach()));
            ModelPart part = m.part();
            float x = part.x;
            float xScale = part.xScale;
            ModelPart right = null;
            ModelPart left = null;
            float rightX = 0f;
            float leftX = 0f;
            pose.pushPose();
            try {
                m.on(model()).translateAndRotate(pose);
                float lifted = 0f;
                if (m.attach().equals("head")) {
                    float dy = headShift(name, where);
                    lifted = -dy;
                    if (dy != 0f) {
                        pose.translate(0f, dy / 16f, 0f);
                    }
                    if (PieceNames.AT_MOUTH.contains(name) && where.get().mouthDx() != 0f) {
                        pose.translate(where.get().mouthDx() / 16f, 0f, 0f);
                    }
                    List<String> corners = PieceNames.MOUTH_CORNERS.get(name);
                    if (corners != null && part.hasChild(corners.get(0)) && part.hasChild(corners.get(1))) {
                        float half = where.get().mouthHalfDx();
                        right = part.getChild(corners.get(0));
                        left = part.getChild(corners.get(1));
                        rightX = right.x;
                        leftX = left.x;
                        right.x = rightX - half;
                        left.x = leftX + half;
                    }
                } else {
                    ArmFit fit = ArmFit.of(slim, m.attach());
                    part.x = x + fit.shiftX();
                    part.xScale = xScale * fit.scaleX();
                }
                if (slotFit.up() != 0 || slotFit.forward() != 0) {
                    pose.translate(0f, -slotFit.up() / 16f, -slotFit.forward() / 16f);
                }
                if (slotFit.size() != 100) {
                    float s = slotFit.size() / 100f;
                    pose.scale(s, s, s);
                }
                if (shell) {
                    SkinShell.Box whole = skinPiece ? SkinPixels.whole(gm) : null;
                    if (whole != null) {
                        Geometry.Cube c = gm.bones().getFirst().cubes().getFirst();
                        SkinShell.Thin t = SkinShell.thin(c.origin().x(), c.origin().y(), c.origin().z(), c.size().x(), c.size().y(), c.size().z(), c.inflate());
                        pose.translate(t.cx() / 16f, t.cy() / 16f, t.cz() / 16f);
                        pose.scale(t.sx(), t.sy(), t.sz());
                        pose.translate(-t.cx() / 16f, -t.cy() / 16f, -t.cz() / 16f);
                        voxelsDrawn = true;
                    } else if (!skinPiece && !m.attach().equals("body")) {
                        // each bone where it is rooted (its pivot: a horn on the side of the head, an ear) moves out by the shell over that spot. Not on the body: the
                        // jacket stands 0.3 off it, a wing or tail sunk that far does not show, and a wing moved out flickered against the sleeves' voxels (shots)
                        int[] pixels = SkinPixels.skin(skin);
                        float liftedNow = lifted; // a head piece already moved up to sit on this skin (FaceOffsets) stands that much further off the top
                        for (Geometry.Bone bone : gm.bones()) {
                            if (!part.hasChild(bone.name())) {
                                continue;
                            }
                            ModelPart child = part.getChild(bone.name());
                            float[] box = bounds(bone, 0f, 0f, 0f, new float[] {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE});
                            var out = SkinShell.push(m.attach(), bone.pivot().x(), bone.pivot().y(), bone.pivot().z(), pixels, slim, SkinLayers3D.sizes(),
                                    face -> box[0] > box[3] ? 0f : SkinShell.outside(m.attach(), face, box) + (face == SkinShell.Face.TOP ? liftedNow : 0f));
                            if (out.isPresent()) {
                                moved.add(new Object[] {child, child.x, child.y, child.z});
                                child.x += out.get()[0];
                                child.y += out.get()[1];
                                child.z += out.get()[2];
                            }
                        }
                    }
                }
                if (buffer == null) {
                    buffer = buffers.getBuffer(RenderType.entityTranslucent(texture));
                }
                part.render(pose, buffer, lit, OverlayTexture.NO_OVERLAY, 0xFF000000 | rgb);
                if (PieceNames.GLOW_PASS.contains(name)) {
                    part.render(pose, buffers.getBuffer(RenderType.eyes(texture)), 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | rgb);
                    buffer = null; // getting another render type's buffer ended this one: the next mount asks again
                }
            } finally {
                pose.popPose();
                part.x = x;
                part.xScale = xScale;
                for (Object[] was : moved) {
                    ModelPart child = (ModelPart) was[0];
                    child.x = (float) was[1];
                    child.y = (float) was[2];
                    child.z = (float) was[3];
                }
                moved.clear();
                if (right != null) {
                    right.x = rightX;
                    left.x = leftX;
                }
            }
        }
        if (voxelsDrawn && !solid) {
            // the piece once more through the outer-layer parts that carry voxels, laid onto their nets: the voxels take its pattern
            int colour = 0xFF000000 | rgb;
            SkinPixels.outer(name, geometry, texture, slim, skin).ifPresent(outer -> {
                VertexConsumer through = buffers.getBuffer(RenderType.entityTranslucent(outer));
                for (int i = 0; i < mounts.size() && i < geometry.mounts().size(); i++) {
                    ModelPart part = SkinLayers3D.outerPart(model(), mounts.get(i).attach());
                    if (SkinPixels.whole(geometry.mounts().get(i)) != null && SkinLayers3D.hasShell(part) && !(legless && mounts.get(i).attach().endsWith("_leg"))) {
                        // the same voxels Skin Layers has just drawn, a hair larger about the part's joint, so ours win the depth test instead of flickering against them
                        pose.pushPose();
                        pose.translate(part.x / 16f, part.y / 16f, part.z / 16f);
                        pose.scale(VOXEL_OVER, VOXEL_OVER, VOXEL_OVER);
                        pose.translate(-part.x / 16f, -part.y / 16f, -part.z / 16f);
                        part.render(pose, through, lit, OverlayTexture.NO_OVERLAY, colour);
                        pose.popPose();
                    }
                }
            });
        }
    }

    /** How much larger the voxels are drawn again with a piece on them. */
    private static final float VOXEL_OVER = 1.01f;

    /** The box round a bone's cubes and its children's, in its part's pixels (min x, y, z, max x, y, z): a cube sits at its bone's pivot, a bone at its parent's; rotations left out. */
    private static float[] bounds(Geometry.Bone bone, float px, float py, float pz, float[] box) {
        float x = px + bone.pivot().x();
        float y = py + bone.pivot().y();
        float z = pz + bone.pivot().z();
        for (Geometry.Cube c : bone.cubes()) {
            box[0] = Math.min(box[0], x + c.origin().x());
            box[1] = Math.min(box[1], y + c.origin().y());
            box[2] = Math.min(box[2], z + c.origin().z());
            box[3] = Math.max(box[3], x + c.origin().x() + c.size().x());
            box[4] = Math.max(box[4], y + c.origin().y() + c.size().y());
            box[5] = Math.max(box[5], z + c.origin().z() + c.size().z());
        }
        bone.children().forEach(k -> bounds(k, x, y, z, box));
        return box;
    }

    /** Pixels down (negative: up) a head piece moves from where it was made, to sit on this skin. */
    private static float headShift(String name, Supplier<FaceOffsets> where) {
        if (PieceNames.AT_EYES.contains(name)) {
            return where.get().eyeDy();
        }
        if (PieceNames.AT_MOUTH.contains(name)) {
            return where.get().mouthDy();
        }
        if (PieceNames.ON_TOP.contains(name)) {
            return -where.get().lift();
        }
        return 0f;
    }
}

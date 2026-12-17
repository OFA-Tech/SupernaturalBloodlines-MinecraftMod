package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.WolfEyeColour;
import net.ofatech.supernaturalbloodlines.core.raceform.EyeLight;
import net.ofatech.supernaturalbloodlines.core.raceform.EyeStyle;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMask;
import net.ofatech.supernaturalbloodlines.core.raceform.VampireEyes;
import net.ofatech.supernaturalbloodlines.core.raceform.VampireFace;
import net.ofatech.supernaturalbloodlines.parts.raceforms.aside.WerewolfAside;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;
import net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook;

/**
 * Vampirism's red eyes and fangs on a player, drawn by us so they sit on the skin's own eyes and mouth. Vampirism's {@code VampirePlayerHeadLayer} draws two
 * textures of Steve's face over the player's head; a mixin ({@code VampireHeadLayerMixin}) cancels that for players while this class can take over, and
 * {@link #draw} puts the same textures on the head moved by {@link VampireFace}, under exactly the rule Vampirism uses: its "render vampire eyes" client option on,
 * the player alive, a vampire level above zero, not disguised, not invisible; the player's own eye type (0 to 16), fang type (0 to 6) and glow option; a glowing
 * eye is drawn with the additive "eyes" render type, a plain one as a cut-out. Vampirism's classes are only on the API jar at build time, so its attributes are
 * read by name; if that fails, {@link #takesOver} is false and Vampirism keeps drawing, unfitted. A hybrid kind (no Vampirism vampire) wears the same eyes and
 * fangs from our own attachment, always while in the human form (not drawn in the world while Werewolves shows a werewolf form; the gallery and the Face fit picture show it anyway).
 */
public final class VampireHead {
    private static final int EYE_TYPES = 17;
    private static final int FANG_TYPES = 7;

    /** What a vampire wears on the face: eye type, fang type and whether the eyes glow. */
    public record Look(int eye, int fang, boolean glowing) {
    }

    private record Handles(Method attributes, Field level, Method special, Field disguised, Field eye, Field fang, Field glow, Object clientConfig, Field renderEyes) {
    }

    private static Handles handles;
    private static boolean failed;
    private static boolean layerOn;

    private VampireHead() {
    }

    /** The pieces layer is on the player renderers: the head layer of Vampirism may give way. */
    public static void layerInstalled() {
        layerOn = true;
    }

    private static synchronized Handles handles() {
        if (handles == null && !failed) {
            try {
                Class<?> attrs = Class.forName("de.teamlapen.vampirism.entity.player.VampirismPlayerAttributes");
                Class<?> special = Class.forName("de.teamlapen.vampirism.entity.player.vampire.VampirePlayerSpecialAttributes");
                Class<?> config = Class.forName("de.teamlapen.vampirism.config.VampirismConfig");
                Object client = config.getField("CLIENT").get(null);
                handles = new Handles(attrs.getMethod("get", Player.class), attrs.getField("vampireLevel"), attrs.getMethod("getVampSpecial"), special.getField("disguised"),
                        special.getField("eyeType"), special.getField("fangType"), special.getField("glowingEyes"), client, client.getClass().getField("renderVampireEyes"));
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                failed = true;
                SupernaturalBloodlines.LOGGER.warn("Race forms: Vampirism's player attributes are not as expected ({}); its eyes and fangs are drawn by Vampirism, not fitted to the skin", e.toString());
            }
        }
        return handles;
    }

    /** Whether Vampirism's head layer should draw nothing for this player because {@link #draw} does. */
    public static boolean takesOver(Player player) {
        return layerOn && player instanceof AbstractClientPlayer && ModList.get().isLoaded("vampirism") && handles() != null;
    }

    /**
     * Werewolves shows a wolf body (beast or survivalist), which has no face of the player's to paint. Werewolves' HUMAN form is a transformed form too, but the
     * player's own head is drawn there, so the eyes belong on it (the owner's rule: they always show the rank colour in that form).
     */
    private static boolean inWolfBody(Player player) {
        return WerewolfAside.transformed(player) && WolfLook.current(player).filter(f -> !"HUMAN".equals(f)).isPresent();
    }

    /** What Vampirism's layer would draw on this player now, or nothing when it would draw nothing (the same conditions it checks). */
    public static Optional<Look> look(Player player) {
        Handles h = handles();
        if (h == null || !ModList.get().isLoaded("vampirism")) {
            return Optional.empty();
        }
        try {
            if (!((ModConfigSpec.BooleanValue) h.renderEyes().get(h.clientConfig())).get() || !player.isAlive()) {
                return Optional.empty();
            }
            if (VampireLook.isHybrid(player)) {
                if (player.isInvisible()) {
                    return Optional.empty();
                }
                LookPreset.Vampire v = player.getData(AppearanceSaved.HYBRID_FACE);
                return Optional.of(new Look(Math.max(0, Math.min(EYE_TYPES - 1, v.eye())), Math.max(0, Math.min(FANG_TYPES - 1, v.fang())), v.glowing()));
            }
            Object attrs = h.attributes().invoke(null, player);
            Object special = h.special().invoke(attrs);
            if (h.level().getInt(attrs) <= 0 || h.disguised().getBoolean(special) || player.isInvisible()) {
                return Optional.empty();
            }
            return Optional.of(new Look(Math.max(0, Math.min(EYE_TYPES - 1, h.eye().getInt(special))), Math.max(0, Math.min(FANG_TYPES - 1, h.fang().getInt(special))),
                    h.glow().getBoolean(special)));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return Optional.empty();
        }
    }

    /** What is drawn on this player now: a gallery tile or hover first, else what Vampirism would draw (a werewolf-like in a wolf body: nothing). */
    private static Optional<Look> current(Player player) {
        return PreviewOverride.vampireFor(player.getUUID()).map(v -> new Look(v.eye(), v.fang(), v.glowing()))
                .or(() -> VampireLook.isHybrid(player) && inWolfBody(player) ? Optional.empty() : look(player));
    }

    /** Whether the eyes of this player are drawn here, in the style they chose: a piece that paints eyes of its own (Luminous' odd eyes) leaves them to this draw. */
    public static boolean drawsEyes(Player player) {
        return takesOver(player) && !pickedType(player);
    }

    private static boolean pickedType(Player player) {
        // a tile's picture owns the eyes, but Supernatural's is this draw's flare look (#1925)
        return FormLooks.eyeThumbnail(player.getUUID()).filter(c -> !net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.supernatural(c)).isPresent()
                || VampireLook.isHybrid(player) && EyeLight.hybridUsesGalleryEyes(EyeMood.picks(player), EyeMood.ranked(player));
    }

    /** The two iris colours of the odd-eyed piece this player wears (RGB, image-left eye first), or null when they wear none. */
    private static int[] oddEyes(Player player) {
        return FormLooks.of(player.getUUID()).stream().flatMap(e -> e.pieces().stream()).map(r -> FaceMask.oddEyes(r.name())).filter(java.util.Objects::nonNull).findFirst().orElse(null);
    }

    /**
     * Draws the eyes and the fangs of this player on the head; nothing when Vampirism would draw nothing. A gallery tile or hover ({@link PreviewOverride#vampireFor})
     * stands in for the player's own look, drawn even for a player who is no vampire (only the gallery of a vampire asks).
     */
    public static void draw(PlayerModel<AbstractClientPlayer> model, PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player) {
        if (!takesOver(player)) {
            return;
        }
        Look look = current(player).orElse(null);
        if (look == null) {
            return;
        }
        ResourceLocation skin = player.getSkin().texture();
        FaceFit fit = player.getData(AppearanceSaved.FACE_FIT);
        FaceMap map = FaceMaps.of(skin).fitted(fit);
        int overlayCoords = LivingEntityRenderer.getOverlayCoords(player, 0f);
        boolean eyesOnHat = model.hat.visible && map.eyesOnOverlay();
        // a werewolf-like that chose Glowing has its rank's colour; everyone else the Eyes tab's colour (own or dark): lit full bright with the eyes render type when
        // glowing, lit like the skin when not
        boolean wolfHuman = VampireLook.isHybrid(player) && WolfLook.current(player).filter("HUMAN"::equals).isPresent();
        // owner 2026-12-13: calm, the Eyes picks (a Custom iris and sclera; the Rank swatch is the default); angry, transformed or flaring, the rank iris (and a hybrid
        // kind's dark sclera) and the glow (EyeLight.now); a Rank swatch is the rank's iris whether a tile is worn or not (owner 2026-12-16)
        EyeLight.Eyes mood = EyeMood.eyes(player, look.glowing() || wolfHuman && WolfEyes.glowsInHuman(player)
                || EyeMood.picks(player).tint() == SlotChoice.RANK && !FormLooks.vampireEyes(player));
        EyeLight.Decision how = EyeLight.decide(VampireLook.isHybrid(player), mood.glow(), EyeStyle.dark(look.eye()), wolfHuman);
        Optional<WolfEyeColour.Colour> rank = how.source() == EyeLight.Source.RANK && mood.iris() < 0 ? WolfEyes.colourOf(player) : Optional.empty();
        int rankCore = mood.iris() >= 0 ? mood.iris() : rank.map(WolfEyeColour.Colour::core).orElse(VampireEyes.NO_RANK);
        int rankRim = rank.map(WolfEyeColour.Colour::rim).orElse(VampireEyes.NO_RANK);
        // the head, or the hat when it covers the eyes; both when Skin Layers 3D's voxels are on the hat (the masks carry their paint on both)
        java.util.List<ModelPart> eyeParts = net.ofatech.supernaturalbloodlines.compat.skinlayers.SkinLayers3D.faceParts(model, eyesOnHat);
        int[] odd = oddEyes(player);
        int oddLeft = odd == null ? VampireEyes.NO_RANK : odd[0];
        int oddRight = odd == null ? VampireEyes.NO_RANK : odd[1];
        // a tile or hover of the gallery shows the style it stands for; in the world a hybrid kind in Werewolves' human form has the dark sclera round its rank iris
        int eye = PreviewOverride.vampireFor(player.getUUID()).isPresent() ? look.eye() : EyeLight.style(look.eye(), VampireLook.isHybrid(player), wolfHuman);
        if (net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.rank(EyeMood.picks(player)) && !EyeMood.ranked(player)) {
            // calm on Natural with the Rank swatch (owner 2026-12-14): the skin's own eyes, only the iris in the rank's colour
            eye = net.ofatech.supernaturalbloodlines.core.raceform.EyeStyle.IRIS.store(false);
        }
        // a werewolf-like's glow is its rank colour added full bright; a pure vampire's is its own colour made more vivid and drawn full bright (a step below the rank glow:
        // its dark own colour added almost nothing as an additive overlay)
        boolean rankGlow = how.fullBright() && rank.isPresent();
        VampireEyes.Layer layer = rankGlow ? VampireEyes.Layer.FLAT : how.fullBright() ? VampireEyes.Layer.VAMPIRE_GLOW : VampireEyes.Layer.ALL;
        // a calm hybrid kind that picked an eye type (owner 2026-12-13: it picks its eyes freely) wears that type, drawn by the pieces; its own eyes are not drawn over it.
        // The race's own eye piece stays under these eyes, as before (#1869)
        boolean pickedType = pickedType(player);
        ResourceLocation eyes = pickedType ? null : VampireMasks.of(skin, eye, fit, eyesOnHat, rankCore, rankRim, layer, oddLeft, oddRight, mood.sclera()).orElse(null);
        EyeLight.VampirePaint paint = EyeLight.vampirePaint(VampireLook.isHybrid(player), pickedType, eyes != null);
        if (paint == EyeLight.VampirePaint.FITTED) {
            // only the iris glows: the sclera, the pupil and a coloured sclera are drawn lit like the skin, the iris pixels full bright on top. Translucent, not cut-out:
            // the mask lies on the skin's own faces, and Iris with a shader pack draws opaque types in any order, so the skin would cover a cut-out mask
            eyeParts.forEach(part -> part.render(pose, buffers.getBuffer(RenderType.entityTranslucent(eyes)), light, overlayCoords));
            if (rankGlow) {
                VampireMasks.of(skin, eye, fit, eyesOnHat, rankCore, rankRim, VampireEyes.Layer.BRIGHT, oddLeft, oddRight)
                        .ifPresent(bright -> eyeParts.forEach(part -> part.render(pose, buffers.getBuffer(RenderType.eyes(bright)), 0xF000F0, overlayCoords)));
            } else if (layer == VampireEyes.Layer.VAMPIRE_GLOW) {
                // a pure vampire's flare (owner 2026-12-13: it read too faint): the vivid iris full bright over it, not added on top as the rank glow is, a step below that
                VampireMasks.of(skin, eye, fit, eyesOnHat, rankCore, rankRim, VampireEyes.Layer.VAMPIRE_BRIGHT, oddLeft, oddRight)
                        .ifPresent(bright -> eyeParts.forEach(part -> part.render(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(bright)), 0xF000F0, overlayCoords)));
            }
        } else if (paint == EyeLight.VampirePaint.ORIGINAL) {
            ResourceLocation original = VampireMasks.original(true, look.eye());
            model.head.render(pose, buffers.getBuffer(look.glowing() ? RenderType.eyes(original) : RenderType.entityTranslucent(original)), light, overlayCoords);
        }
        boolean fangsOnHat = model.hat.visible && VampireFace.mouthOnOverlay(map);
        ResourceLocation fangs = VampireMasks.of(skin, false, look.fang(), fit, fangsOnHat).orElse(null);
        ResourceLocation fangTexture = fangs != null ? fangs : VampireMasks.original(false, look.fang());
        // Vampirism's own fang texture (no mask) has nothing on the hat: it stays on the head
        java.util.List<ModelPart> fangParts = fangs != null ? net.ofatech.supernaturalbloodlines.compat.skinlayers.SkinLayers3D.faceParts(model, fangsOnHat) : java.util.List.of(model.head);
        fangParts.forEach(part -> part.render(pose, buffers.getBuffer(RenderType.entityTranslucent(fangTexture)), light, overlayCoords));
    }
}

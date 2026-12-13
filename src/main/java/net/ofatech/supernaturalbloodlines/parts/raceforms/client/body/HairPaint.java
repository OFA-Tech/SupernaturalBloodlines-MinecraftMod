package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.HairRecolour;
import net.ofatech.supernaturalbloodlines.core.raceform.Tint;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * The player's own hair in the colour of the Hair slot: a mask made from the skin ({@link HairRecolour}), drawn through the head and the hat of the player's own model,
 * one texture per (skin, colour, face fit) and kept. Nothing is drawn when no colour is chosen, so no race or character changes the hair of anyone by itself.
 */
public final class HairPaint {
    private static final int LIMIT = 48;
    private static final Map<Key, Integer> NATURAL = new LinkedHashMap<>();

    private record Key(ResourceLocation skin, int rgb, FaceFit fit) {
    }

    private static final Map<Key, Optional<ResourceLocation>> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Optional<ResourceLocation>> eldest) {
            if (size() <= LIMIT) {
                return false;
            }
            eldest.getValue().ifPresent(rl -> Minecraft.getInstance().getTextureManager().release(rl));
            return true;
        }
    };

    private static volatile UUID previewPlayer;
    private static volatile Optional<Integer> previewColour = Optional.empty();

    private HairPaint() {
    }

    /** Called around one gallery render of the Hair slot's tile: the player is drawn with this choice's colour (empty: their own hair). */
    public static void preview(UUID player, Optional<Integer> colour, Runnable draw) {
        previewPlayer = player;
        previewColour = colour;
        try {
            draw.run();
        } finally {
            previewPlayer = null;
            previewColour = Optional.empty();
        }
    }

    /** The colour (0xrrggbb) of the hair this player wears now, if they chose one: the gallery's preview first, then the saved choice of the form they are in. */
    public static Optional<Integer> colourOf(AbstractClientPlayer player) {
        if (player.getUUID().equals(previewPlayer)) {
            return previewColour;
        }
        var view = player.getData(RaceFormSaved.VIEW);
        Form form = view.form() == Form.TRUE && !view.family().isEmpty() ? Form.TRUE : Form.HUMAN;
        FormChoices choices = PreviewOverride.choices(player.getUUID(), form, player.getData(AppearanceSaved.LOOKS));
        return colourOf(choices.of(Slot.HAIR));
    }

    /** The colour a Hair choice dyes the hair: its Custom colour, else the colour of its piece; empty for the player's own hair. */
    public static Optional<Integer> colourOf(net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice hair) {
        if (net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.isCustom(hair.tint())) {
            return Optional.of(hair.tint() & 0xFFFFFF);
        }
        return hair.cleaned(Slot.HAIR).pieces().orElse(java.util.List.of()).stream().map(SlotCatalog::hairColour).flatMap(Optional::stream).findFirst();
    }

    /** Draws the recoloured hair over the head and the hat; render thread only. */
    public static void draw(PlayerModel<AbstractClientPlayer> model, PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player) {
        Optional<Integer> colour = colourOf(player);
        if (colour.isEmpty()) {
            return;
        }
        ResourceLocation skin = player.getSkin().texture();
        Optional<ResourceLocation> mask = of(skin, colour.get(), player.getData(AppearanceSaved.FACE_FIT));
        if (mask.isEmpty()) {
            return;
        }
        var buffer = buffers.getBuffer(RenderType.entityTranslucent(mask.get()));
        model.head.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        if (model.hat.visible) {
            model.hat.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        }
    }

    public static Optional<ResourceLocation> of(ResourceLocation skin, int rgb, FaceFit fit) {
        Key key = new Key(skin, rgb, fit);
        Optional<ResourceLocation> made = CACHE.get(key);
        if (made == null) {
            made = make(key);
            CACHE.put(key, made);
        }
        return made;
    }

    public static void clear() {
        NATURAL.clear();
        CACHE.values().forEach(rl -> rl.ifPresent(r -> Minecraft.getInstance().getTextureManager().release(r)));
        CACHE.clear();
    }

    public static int natural(ResourceLocation skin, FaceFit fit) {
        Key key = new Key(skin, Tint.NONE, fit);
        Integer cached = NATURAL.get(key);
        if (cached != null) {
            return cached;
        }
        int rgb = Tint.NONE;
        try {
            int[] pixels = pixels(skin);
            if (pixels != null) {
                rgb = HairRecolour.average(pixels, FaceMaps.of(skin).fitted(fit));
            }
        } catch (RuntimeException | LinkageError e) {
            SupernaturalBloodlines.LOGGER.warn("Cannot sample hair for {}: {}", skin, e.toString());
        }
        if (NATURAL.size() >= LIMIT) {
            NATURAL.remove(NATURAL.keySet().iterator().next());
        }
        NATURAL.put(key, rgb);
        return rgb;
    }

    private static int[] pixels(ResourceLocation texture) {
        try (NativeImage skin = SkinImages.read(texture)) {
            if (skin == null || skin.getWidth() < 64 || skin.getHeight() < 32) {
                return null;
            }
            int[] argb = new int[64 * 64];
            for (int y = 0; y < Math.min(64, skin.getHeight()); y++) {
                for (int x = 0; x < 64; x++) {
                    argb[y * 64 + x] = SkinImages.argb(skin.getPixelRGBA(x, y));
                }
            }
            return argb;
        }
    }

    private static Optional<ResourceLocation> make(Key key) {
        try {
            int[] argb = pixels(key.skin());
            if (argb == null) {
                return Optional.empty();
            }
            int[] out = HairRecolour.mask(argb, FaceMaps.of(key.skin()).fitted(key.fit()), key.rgb());
            NativeImage image = new NativeImage(64, 64, false);
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    image.setPixelRGBA(x, y, SkinImages.argb(out[y * 64 + x]));
                }
            }
            String text = key.skin() + "|" + key.rgb() + "|" + key.fit();
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "hair_mask/" + UUID.nameUUIDFromBytes(text.getBytes(StandardCharsets.UTF_8)));
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
            return Optional.of(id);
        } catch (RuntimeException | LinkageError e) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: the hair mask of the skin {} could not be made ({}); the hair is left as it is", key.skin(), e.toString());
            return Optional.empty();
        }
    }
}

package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.platform.NativeImage;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMask;

/**
 * The mask of a face piece made for one skin: the 64x64 texture {@link FaceMask} paints at the skin's own eyes, with the player's nudges applied, registered once
 * under our own name per (skin, piece, nudges, layer) and kept. A mask that cannot be made gives nothing, and the piece's static texture (Steve's pixels) is used.
 */
public final class FaceMasks {
    private static final int LIMIT = 64;

    private record Key(ResourceLocation skin, String piece, FaceFit fit, boolean overlay) {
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

    private FaceMasks() {
    }

    /** The mask of this piece for this skin; render thread only. */
    public static Optional<ResourceLocation> of(ResourceLocation skin, String piece, FaceFit fit, boolean overlay) {
        Key key = new Key(skin, piece, fit, overlay);
        Optional<ResourceLocation> made = CACHE.get(key);
        if (made == null) {
            made = make(key);
            CACHE.put(key, made);
        }
        return made;
    }

    public static void clear() {
        CACHE.values().forEach(rl -> rl.ifPresent(r -> Minecraft.getInstance().getTextureManager().release(r)));
        CACHE.clear();
    }

    private static Optional<ResourceLocation> make(Key key) {
        try {
            FaceMap map = FaceMaps.of(key.skin()).fitted(key.fit());
            // the paint on the hat too, on Skin Layers 3D's voxels (unused without it: the head's cube never reads the hat's pixels)
            int[] argb = net.ofatech.supernaturalbloodlines.core.raceform.SkinShell.withOuterCopy(FaceMask.paint(key.piece(), map, key.overlay()), SkinPixels.forShell(key.skin()));
            NativeImage image = new NativeImage(64, 64, false);
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    image.setPixelRGBA(x, y, SkinImages.argb(argb[y * 64 + x]));
                }
            }
            String text = key.skin() + "|" + key.piece() + "|" + key.fit() + "|" + key.overlay();
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID,
                    "face_mask/" + UUID.nameUUIDFromBytes(text.getBytes(StandardCharsets.UTF_8)));
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
            return Optional.of(id);
        } catch (RuntimeException | LinkageError e) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: the {} mask of the skin {} could not be made ({}); the default one is used", key.piece(), key.skin(), e.toString());
            return Optional.empty();
        }
    }
}

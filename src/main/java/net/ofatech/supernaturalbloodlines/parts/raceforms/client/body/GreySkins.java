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
import net.ofatech.supernaturalbloodlines.core.raceform.Grey;

/**
 * The player's own skin drawn grey: a copy of the skin texture with every pixel pulled toward its luminance and darkened ({@link Grey}), made once per skin
 * and look by reading the loaded texture back from the GPU, and kept in the texture manager under our own name. A vertex colour cannot do this (it only
 * multiplies the skin's colours), so the player renderer is handed this texture instead. A skin that cannot be read gives nothing, and is drawn as it is.
 */
public final class GreySkins {
    private static final int LIMIT = 24;
    private static final Map<String, Optional<ResourceLocation>> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Optional<ResourceLocation>> eldest) {
            if (size() <= LIMIT) {
                return false;
            }
            eldest.getValue().ifPresent(rl -> Minecraft.getInstance().getTextureManager().release(rl));
            return true;
        }
    };

    private GreySkins() {
    }

    /** The greyed copy of this skin; render thread only. */
    public static Optional<ResourceLocation> of(ResourceLocation skin, float grey, int tint) {
        String key = skin + "|" + grey + "|" + tint;
        Optional<ResourceLocation> made = CACHE.get(key);
        if (made == null) {
            made = make(skin, grey, tint, key);
            CACHE.put(key, made);
        }
        return made;
    }

    public static void clear() {
        CACHE.values().forEach(rl -> rl.ifPresent(r -> Minecraft.getInstance().getTextureManager().release(r)));
        CACHE.clear();
    }

    private static Optional<ResourceLocation> make(ResourceLocation skin, float grey, int tint, String key) {
        try {
            var textures = Minecraft.getInstance().getTextureManager();
            NativeImage image = SkinImages.read(skin);
            if (image == null) {
                return Optional.empty();
            }
            int w = image.getWidth();
            int h = image.getHeight();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int out = Grey.pixel(SkinImages.argb(image.getPixelRGBA(x, y)), grey, tint);
                    image.setPixelRGBA(x, y, SkinImages.argb(out));
                }
            }
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID,
                    "grey_skin/" + UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)));
            textures.register(id, new DynamicTexture(image));
            return Optional.of(id);
        } catch (RuntimeException | LinkageError e) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: the skin {} could not be greyed ({}); it is drawn as it is", skin, e.toString());
            return Optional.empty();
        }
    }
}

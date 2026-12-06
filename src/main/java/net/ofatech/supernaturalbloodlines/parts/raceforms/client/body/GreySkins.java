package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.platform.GlStateManager;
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
    private static final int GL_TEXTURE_2D = 3553;
    private static final int GL_TEXTURE_WIDTH = 4096;
    private static final int GL_TEXTURE_HEIGHT = 4097;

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
            textures.getTexture(skin).bind();
            int w = GlStateManager._getTexLevelParameter(GL_TEXTURE_2D, 0, GL_TEXTURE_WIDTH);
            int h = GlStateManager._getTexLevelParameter(GL_TEXTURE_2D, 0, GL_TEXTURE_HEIGHT);
            if (w <= 0 || h <= 0) {
                return Optional.empty();
            }
            NativeImage image = new NativeImage(w, h, false);
            image.downloadTexture(0, false);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int abgr = image.getPixelRGBA(x, y);
                    int argb = abgr & 0xff00ff00 | (abgr & 0xff) << 16 | abgr >> 16 & 0xff;
                    int out = Grey.pixel(argb, grey, tint);
                    image.setPixelRGBA(x, y, out & 0xff00ff00 | (out & 0xff) << 16 | out >> 16 & 0xff);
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

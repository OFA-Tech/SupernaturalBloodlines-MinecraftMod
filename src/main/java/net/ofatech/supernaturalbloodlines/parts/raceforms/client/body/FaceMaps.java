package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;

/**
 * The feature map of each skin, found once from the skin texture read back from the GPU (the same readback the grey skin uses) and kept per texture, never
 * worked out per frame, with the 8x8 head front and hat front it was found from (the Face fit preview draws them). A skin that cannot be read, or is not 64
 * pixels wide, gets Steve's positions ({@link FaceMap#STEVE}) and Steve's skin tone for its pixels, and is not tried again.
 */
public final class FaceMaps {
    private static final int LIMIT = 48;

    /** What was read of a skin: its map and the 64 ARGB pixels of the face front and of the hat front (null for a skin with no hat layer). */
    public record Read(FaceMap map, int[] face, int[] hat) {
    }

    private static final Map<ResourceLocation, Read> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ResourceLocation, Read> eldest) {
            return size() > LIMIT;
        }
    };

    private FaceMaps() {
    }

    /** The map of this skin; render thread only. */
    public static FaceMap of(ResourceLocation skin) {
        return read(skin).map();
    }

    /** The map and the pixels of this skin; render thread only. */
    public static Read read(ResourceLocation skin) {
        Read made = CACHE.get(skin);
        if (made == null) {
            made = make(skin);
            CACHE.put(skin, made);
        }
        return made;
    }

    public static void clear() {
        CACHE.clear();
    }

    private static Read make(ResourceLocation skin) {
        try (NativeImage image = SkinImages.read(skin)) {
            if (image == null || image.getWidth() < 64 || image.getHeight() < 16) {
                return steve();
            }
            int[] face = region(image, 8);
            int[] hat = image.getHeight() >= 16 ? region(image, 40) : null;
            return new Read(FaceMap.of(face, hat), face, hat);
        } catch (RuntimeException | LinkageError e) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: the face of the skin {} could not be read ({}); marks go where Steve's would", skin, e.toString());
            return steve();
        }
    }

    private static Read steve() {
        int[] plain = new int[64];
        java.util.Arrays.fill(plain, FaceMap.STEVE.skin());
        return new Read(FaceMap.STEVE, plain, null);
    }

    private static int[] region(NativeImage image, int x0) {
        int[] out = new int[64];
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                out[y * 8 + x] = SkinImages.argb(image.getPixelRGBA(x0 + x, 8 + y));
            }
        }
        return out;
    }
}

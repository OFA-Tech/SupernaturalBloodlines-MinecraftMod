package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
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
import net.ofatech.supernaturalbloodlines.core.raceform.EyeStyle;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.VampireEyes;
import net.ofatech.supernaturalbloodlines.core.raceform.VampireFace;

/**
 * A vampire's eyes and fangs made for one skin: the eyes are the skin's own eye colour or a dark version of it ({@link VampireEyes}); the fangs are Vampirism's own
 * texture (read at runtime by its resource name, never copied into this mod) moved onto the skin's mouth by {@link VampireFace}. Registered once under our own name
 * per (skin, kind, style or type, nudges, layer) and kept, with its pixels for the Face fit preview. A texture that cannot be read or made gives nothing, and the
 * caller draws Vampirism's texture as it is.
 */
public final class VampireMasks {
    private static final int LIMIT = 64;
    private static final String NAMESPACE = "vampirism";

    private record Key(ResourceLocation skin, boolean eyes, int type, FaceFit fit, boolean overlay, int rankCore, int rankRim, VampireEyes.Layer layer, int oddLeft, int oddRight, int sclera) {
    }

    /** The registered texture and the 64x64 ARGB it was made from. */
    public record Made(ResourceLocation texture, int[] argb) {
    }

    private static final Map<Key, Optional<Made>> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Optional<Made>> eldest) {
            if (size() <= LIMIT) {
                return false;
            }
            eldest.getValue().ifPresent(m -> Minecraft.getInstance().getTextureManager().release(m.texture()));
            return true;
        }
    };

    private VampireMasks() {
    }

    /** Vampirism's own texture of this eye or fang type: what it draws on Steve's face. */
    public static ResourceLocation original(boolean eyes, int type) {
        return ResourceLocation.fromNamespaceAndPath(NAMESPACE, "textures/entity/vanilla/" + (eyes ? "eyes" : "fangs") + type + ".png");
    }

    /** The mask of eye style or fang type {@code type} for this skin; render thread only. */
    public static Optional<ResourceLocation> of(ResourceLocation skin, boolean eyes, int type, FaceFit fit, boolean overlay) {
        return made(skin, eyes, type, fit, overlay).map(Made::texture);
    }

    /** The same mask with its pixels. */
    public static Optional<Made> made(ResourceLocation skin, boolean eyes, int type, FaceFit fit, boolean overlay) {
        return made(skin, eyes, type, fit, overlay, VampireEyes.NO_RANK, VampireEyes.NO_RANK, VampireEyes.Layer.ALL);
    }

    /** The mask of eye style {@code type} in a werewolf rank's colour ({@code rankCore} an RGB; see {@link VampireEyes#paint}); a negative core is the skin's own; {@code layer} the pixels that glow, the others, or all. */
    public static Optional<ResourceLocation> of(ResourceLocation skin, boolean eyes, int type, FaceFit fit, boolean overlay, int rankCore, int rankRim, VampireEyes.Layer layer) {
        return made(skin, eyes, type, fit, overlay, rankCore, rankRim, layer).map(Made::texture);
    }

    public static Optional<Made> made(ResourceLocation skin, boolean eyes, int type, FaceFit fit, boolean overlay, int rankCore, int rankRim, VampireEyes.Layer layer) {
        return made(skin, eyes, type, fit, overlay, rankCore, rankRim, layer, VampireEyes.NO_RANK, VampireEyes.NO_RANK);
    }

    /** The mask of eye style {@code type} with odd eyes (see {@link VampireEyes#paint}); negative colours are the skin's own. */
    public static Optional<ResourceLocation> of(ResourceLocation skin, int type, FaceFit fit, boolean overlay, int rankCore, int rankRim, VampireEyes.Layer layer, int oddLeft, int oddRight) {
        return made(skin, true, type, fit, overlay, rankCore, rankRim, layer, oddLeft, oddRight).map(Made::texture);
    }

    public static Optional<Made> made(ResourceLocation skin, boolean eyes, int type, FaceFit fit, boolean overlay, int rankCore, int rankRim, VampireEyes.Layer layer, int oddLeft, int oddRight) {
        return made(skin, eyes, type, fit, overlay, rankCore, rankRim, layer, oddLeft, oddRight, VampireEyes.NO_RANK);
    }

    /** The same with the player's sclera colour ({@code sclera} an RGB, negative for the style's own; owner 2026-12-13). */
    public static Optional<ResourceLocation> of(ResourceLocation skin, int type, FaceFit fit, boolean overlay, int rankCore, int rankRim, VampireEyes.Layer layer, int oddLeft, int oddRight, int sclera) {
        return made(skin, true, type, fit, overlay, rankCore, rankRim, layer, oddLeft, oddRight, sclera).map(Made::texture);
    }

    public static Optional<Made> made(ResourceLocation skin, boolean eyes, int type, FaceFit fit, boolean overlay, int rankCore, int rankRim, VampireEyes.Layer layer, int oddLeft, int oddRight,
            int sclera) {
        Key key = new Key(skin, eyes, eyes ? EyeStyle.normalise(type) : type, fit, overlay, rankCore, rankRim, layer, oddLeft, oddRight, sclera);
        Optional<Made> made = CACHE.get(key);
        if (made == null) {
            made = make(key);
            CACHE.put(key, made);
        }
        return made;
    }

    public static void clear() {
        CACHE.values().forEach(m -> m.ifPresent(r -> Minecraft.getInstance().getTextureManager().release(r.texture())));
        CACHE.clear();
    }

    private static Optional<Made> make(Key key) {
        try {
            FaceMaps.Read skin = FaceMaps.read(key.skin());
            FaceMap map = skin.map().fitted(key.fit());
            // the eyes are the skin's own eye colour (or a dark version of it), the fangs Vampirism's texture moved onto the skin's mouth
            int[] argb = key.eyes() ? VampireEyes.paint(skin.face(), skin.hat(), map, key.type(), key.overlay(), key.rankCore(), key.rankRim(), key.layer(), key.oddLeft(), key.oddRight(), key.sclera())
                    : VampireFace.fangs(read(original(false, key.type())), map, key.overlay());
            // the texture also carries the paint on the hat, for Skin Layers 3D's voxels in front of the face (Made keeps the mask as painted)
            int[] drawn = net.ofatech.supernaturalbloodlines.core.raceform.SkinShell.withOuterCopy(argb, SkinPixels.forShell(key.skin()));
            NativeImage image = new NativeImage(64, 64, false);
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    image.setPixelRGBA(x, y, SkinImages.argb(drawn[y * 64 + x]));
                }
            }
            String text = key.skin() + "|" + key.eyes() + "|" + key.type() + "|" + key.fit() + "|" + key.overlay() + "|" + key.rankCore() + "|" + key.rankRim() + "|" + key.layer() + "|" + key.oddLeft() + "|" + key.oddRight() + "|" + key.sclera();
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID,
                    "vampire_mask/" + UUID.nameUUIDFromBytes(text.getBytes(StandardCharsets.UTF_8)));
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
            return Optional.of(new Made(id, argb));
        } catch (IOException | RuntimeException | LinkageError e) {
            SupernaturalBloodlines.LOGGER.warn("Race forms: Vampirism's {} {} for the skin {} could not be fitted ({}); Vampirism's own is drawn", key.eyes() ? "eyes" : "fangs", key.type(), key.skin(), e.toString());
            return Optional.empty();
        }
    }

    private static int[] read(ResourceLocation texture) throws IOException {
        var resource = Minecraft.getInstance().getResourceManager().getResourceOrThrow(texture);
        try (var in = resource.open(); NativeImage image = NativeImage.read(in)) {
            if (image.getWidth() != 64 || image.getHeight() != 64) {
                throw new IOException("not 64x64: " + texture);
            }
            int[] out = new int[64 * 64];
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    out[y * 64 + x] = SkinImages.argb(image.getPixelRGBA(x, y));
                }
            }
            return out;
        }
    }
}

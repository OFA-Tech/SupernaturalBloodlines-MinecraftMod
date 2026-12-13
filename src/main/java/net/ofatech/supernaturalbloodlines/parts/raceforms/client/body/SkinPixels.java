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
import net.ofatech.supernaturalbloodlines.core.raceform.Geometry;
import net.ofatech.supernaturalbloodlines.core.raceform.SkinShell;

/**
 * What the Skin Layers 3D compat reads off textures (render thread only): a skin's pixels (where its outer layer has voxels), and a skin piece's texture laid onto the
 * outer layer's nets, so the piece can be drawn through the hat, jacket, sleeves and trousers and land on the voxels. Both cached, released by {@link #clear}.
 */
public final class SkinPixels {
    private static final Map<ResourceLocation, int[]> SKINS = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ResourceLocation, int[]> eldest) {
            return size() > 32;
        }
    };
    private static final Map<String, Optional<ResourceLocation>> OUTER = new LinkedHashMap<>();

    private SkinPixels() {
    }

    /** The 64x64 skin as ARGB, or null when it is not 64x64. */
    public static int[] skin(ResourceLocation skin) {
        if (SKINS.containsKey(skin)) {
            return SKINS.get(skin);
        }
        int[] out = null;
        try (NativeImage image = SkinImages.read(skin)) {
            if (image != null && image.getWidth() == 64 && image.getHeight() == 64) {
                out = new int[64 * 64];
                for (int y = 0; y < 64; y++) {
                    for (int x = 0; x < 64; x++) {
                        out[y * 64 + x] = SkinImages.argb(image.getPixelRGBA(x, y));
                    }
                }
            }
        } catch (RuntimeException e) {
            SupernaturalBloodlines.LOGGER.warn("Skin Layers 3D compat: the skin {} could not be read ({})", skin, e.toString());
        }
        SKINS.put(skin, out);
        return out;
    }

    /** The skin's pixels when Skin Layers 3D is loaded (its voxels are where they are opaque), else null: a mask then carries its paint on every hat pixel. */
    public static int[] forShell(ResourceLocation skin) {
        return net.neoforged.fml.ModList.get().isLoaded("skinlayers3d") ? skin(skin) : null;
    }

    /**
     * The piece's texture on the outer layer's nets of the parts it covers whole (a mount of one cube the size of the part), only where the skin has a voxel, as a 64x64
     * texture; empty when no mount covers a part whole or the skin cannot be read.
     */
    public static Optional<ResourceLocation> outer(String piece, Geometry geometry, ResourceLocation texture, boolean slim, ResourceLocation skin) {
        String key = piece + "|" + texture + "|" + slim + "|" + skin;
        Optional<ResourceLocation> made = OUTER.get(key);
        if (made == null) {
            int[] pixels = skin(skin);
            made = pixels == null ? Optional.empty() : make(key, geometry, texture, slim, pixels);
            OUTER.put(key, made);
        }
        return made;
    }

    /** The cube of a mount that covers its part whole, as its texture net, or null. */
    public static SkinShell.Box whole(Geometry.Mount mount) {
        if (mount.bones().size() != 1 || !mount.bones().getFirst().children().isEmpty() || mount.bones().getFirst().cubes().size() != 1) {
            return null;
        }
        Geometry.Cube c = mount.bones().getFirst().cubes().getFirst();
        int w = Math.round(c.size().x());
        int h = Math.round(c.size().y());
        int d = Math.round(c.size().z());
        boolean fits = switch (mount.attach()) {
            case "head" -> w == 8 && h == 8 && d == 8;
            case "body" -> w == 8 && h == 12 && d == 4;
            case "right_arm", "left_arm", "right_leg", "left_leg" -> w == 4 && h == 12 && d == 4;
            default -> false;
        };
        return fits ? new SkinShell.Box(Math.round(c.u()), Math.round(c.v()), w, h, d) : null;
    }

    private static Optional<ResourceLocation> make(String key, Geometry geometry, ResourceLocation texture, boolean slim, int[] skin) {
        try (NativeImage image = SkinImages.read(texture)) {
            if (image == null) {
                return Optional.empty();
            }
            int w = image.getWidth();
            int h = image.getHeight();
            int[] src = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    src[y * w + x] = SkinImages.argb(image.getPixelRGBA(x, y));
                }
            }
            // a texture larger than its geometry says (an upscaled pack) is read at the geometry's pixel size
            int scale = Math.max(1, w / Math.max(1, geometry.texWidth()));
            int[] out = new int[64 * 64];
            boolean any = false;
            for (Geometry.Mount m : geometry.mounts()) {
                SkinShell.Box from = whole(m);
                SkinShell.Box to = SkinShell.outer(m.attach(), slim);
                if (from != null && to != null) {
                    SkinShell.copyNet(downscale(src, w, h, scale), w / scale, h / scale, from, to, out);
                    any = true;
                }
            }
            if (!any) {
                return Optional.empty();
            }
            SkinShell.onlyWhereVoxels(out, skin, slim);
            NativeImage made = new NativeImage(64, 64, false);
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    made.setPixelRGBA(x, y, SkinImages.argb(out[y * 64 + x]));
                }
            }
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "skin_layers/" + UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)));
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(made));
            return Optional.of(id);
        } catch (RuntimeException e) {
            SupernaturalBloodlines.LOGGER.warn("Skin Layers 3D compat: {} could not be laid onto the outer layer ({}); it stays flat", key, e.toString());
            return Optional.empty();
        }
    }

    private static int[] downscale(int[] src, int w, int h, int scale) {
        if (scale == 1) {
            return src;
        }
        int[] out = new int[(w / scale) * (h / scale)];
        for (int y = 0; y < h / scale; y++) {
            for (int x = 0; x < w / scale; x++) {
                out[y * (w / scale) + x] = src[y * scale * w + x * scale];
            }
        }
        return out;
    }

    /** Lets every cached texture go (a skin changed, or the player logged out). */
    public static void clear() {
        SKINS.clear();
        OUTER.values().forEach(rl -> rl.ifPresent(r -> Minecraft.getInstance().getTextureManager().release(r)));
        OUTER.clear();
    }
}

package net.ofatech.supernaturalbloodlines.shared.appearance;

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
import net.ofatech.supernaturalbloodlines.core.appearance.WolfEyeColour;
import net.ofatech.supernaturalbloodlines.core.appearance.WolfEyeShapes;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMask;
import net.ofatech.supernaturalbloodlines.core.raceform.FurTint;
import net.ofatech.supernaturalbloodlines.core.raceform.PartRamps;
import net.ofatech.supernaturalbloodlines.core.raceform.WolfEyePaint;

/**
 * The textures this mod makes for werewolves, registered once under our own name and kept: Werewolves' eye pixels painted in the rank's colour, and the same colour on
 * the eyes of a player's own skin. Werewolves' textures are read at runtime by their resource names and never copied. Render thread only; one that cannot be made
 * gives nothing, and the caller draws what Werewolves draws (or nothing).
 */
public final class WolfTextures {
    private static final int LIMIT = 96;

    private record Key(String kind, String what, int a, int b, int c) {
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

    private WolfTextures() {
    }

    public static ResourceLocation piece(String name, ResourceLocation source) {
        return PartRamps.has(name) ? tinted(name, source, -1, -1, -1, "", false) : source;
    }

    /** Tint each material once per palette, then apply a body’s custom colours and eye style. */
    public static ResourceLocation tinted(String name, ResourceLocation source, int scales, int plate, int sail, String eyes, boolean spots) {
        return tinted(name, source, scales, plate, sail, eyes, spots ? "spot_rows" : "midnight");
    }

    /** As above for the drake, whose Scales choice ({@code scalesPart}) also decides its armour, head and spike colours. */
    public static ResourceLocation tinted(String name, ResourceLocation source, int scales, int plate, int sail, String eyes, String scalesPart) {
        Key key = new Key("tinted", source + "|" + eyes + "|" + scalesPart, scales, plate, sail);
        return cached(key, () -> {
            try (NativeImage image = read(source)) {
                int w = image.getWidth(), h = image.getHeight();
                int[] pixels = new int[w * h];
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        int pixel = PartRamps.tint(name, argb(image.getPixelRGBA(x, y)));
                        pixels[y * w + x] = eyes.isEmpty() ? pixel : net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks.paint(pixel, scales, plate, sail, eyes, scalesPart);
                    }
                }
                return Optional.of(register("tinted", key.toString(), w, h, pixels));
            } catch (IOException | RuntimeException e) {
                SupernaturalBloodlines.LOGGER.warn("Race forms: cannot tint {}", source, e);
                return Optional.empty();
            }
        }).orElse(source);
    }

    /**
     * A texture on a grey ramp: each pixel's luminance, the brightest made white, so a Custom colour multiplied over it keeps the painting's light and shade in that
     * colour (owner 2026-12-13: colour variants share one grey ramp). The source is the coloured texture, so the default looks never change.
     */
    public static ResourceLocation grey(ResourceLocation source) {
        Key key = new Key("grey", source.toString(), 0, 0, 0);
        return cached(key, () -> {
            try (NativeImage image = read(source)) {
                int w = image.getWidth(), h = image.getHeight();
                int[] pixels = new int[w * h];
                for (int i = 0; i < pixels.length; i++) {
                    pixels[i] = argb(image.getPixelRGBA(i % w, i / w));
                }
                return Optional.of(register("grey", key.toString(), w, h, net.ofatech.supernaturalbloodlines.core.raceform.GreyRamp.of(pixels)));
            } catch (IOException | RuntimeException e) {
                SupernaturalBloodlines.LOGGER.warn("Race forms: cannot make the grey ramp of {}", source, e);
                return Optional.empty();
            }
        }).orElse(source);
    }

    /** The full-bright glow layer of the drake's wing veins in the membrane colour ({@link net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks#veinGlow}). */
    public static Optional<ResourceLocation> veinGlow(String name, ResourceLocation source, int sail) {
        Key key = new Key("veins", source.toString(), sail, 0, 0);
        return cached(key, () -> {
            try (NativeImage image = read(source)) {
                int w = image.getWidth(), h = image.getHeight();
                int[] pixels = new int[w * h];
                for (int i = 0; i < pixels.length; i++) {
                    pixels[i] = net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks.veinGlow(PartRamps.tint(name, argb(image.getPixelRGBA(i % w, i / w))), sail);
                }
                return Optional.of(register("veins", key.toString(), w, h, pixels));
            } catch (IOException | RuntimeException e) {
                SupernaturalBloodlines.LOGGER.warn("Race forms: cannot make the vein glow of {}", source, e);
                return Optional.empty();
            }
        });
    }

    public static void clear() {
        CACHE.values().forEach(rl -> rl.ifPresent(r -> Minecraft.getInstance().getTextureManager().release(r)));
        CACHE.clear();
    }

    /** An ARGB pixel from the image's ABGR one. */
    static int argb(int abgr) {
        return abgr & 0xff00ff00 | (abgr & 0xff) << 16 | abgr >> 16 & 0xff;
    }

    private static Optional<ResourceLocation> cached(Key key, java.util.function.Supplier<Optional<ResourceLocation>> make) {
        Optional<ResourceLocation> made = CACHE.get(key);
        if (made == null) {
            made = make.get();
            CACHE.put(key, made);
        }
        return made;
    }

    static NativeImage read(ResourceLocation texture) throws IOException {
        var resource = Minecraft.getInstance().getResourceManager().getResourceOrThrow(texture);
        try (var in = resource.open()) {
            return NativeImage.read(in);
        }
    }

    static ResourceLocation register(String path, String identity, int w, int h, int[] argb) {
        NativeImage image = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = argb[y * w + x];
                image.setPixelRGBA(x, y, p & 0xff00ff00 | (p & 0xff) << 16 | p >> 16 & 0xff);
            }
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path + "/" + UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8)));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
        return id;
    }

    /** Werewolves' eye texture of this type with its pixels (of this part: the lit centre that glows, the darker rest, or all) in the colour (128x64, laid out like its beast and survivalist skins). */
    public static Optional<ResourceLocation> eyes(int eyeType, WolfEyeColour.Colour colour, WolfEyePaint.Part part) {
        int shapeType = WolfEyeShapes.typeOf(WolfEyeShapes.shape(eyeType));
        return cached(new Key("wolf_eyes", part.name(), shapeType, colour.core(), colour.rim()), () -> {
            ResourceLocation source = ResourceLocation.fromNamespaceAndPath("werewolves", "textures/entity/werewolf/eye/eye_" + shapeType + ".png");
            try (NativeImage image = read(source)) {
                if (image.getWidth() != 128 || image.getHeight() != 64) {
                    throw new IOException("not 128x64: " + source);
                }
                int[] texture = new int[128 * 64];
                for (int y = 0; y < 64; y++) {
                    for (int x = 0; x < 128; x++) {
                        texture[y * 128 + x] = argb(image.getPixelRGBA(x, y));
                    }
                }
                return Optional.of(register("wolf_eyes", "eyes|" + shapeType + "|" + colour + "|" + part, 128, 64, WolfEyePaint.recolour(texture, colour, part)));
            } catch (IOException | RuntimeException | LinkageError e) {
                SupernaturalBloodlines.LOGGER.warn("Werewolves: the eyes {} could not be painted ({}); none are drawn", shapeType, e.toString());
                return Optional.empty();
            }
        });
    }

    /** The fur pattern of each wolf form: one of Werewolves' own skins, the pale grey one with the most detail, recoloured by {@link FurTint}. */
    private static final int PATTERN_INDEX = 9;

    /**
     * Werewolves' pattern of this form tinted to {@code rgb}: the fur of {@code BEAST} or {@code SURVIVALIST} (128x64, laid out like its skins) or the ears and claws
     * of {@code HUMAN} (64x32, the brown ones, the one with the most detail).
     */
    public static Optional<ResourceLocation> fur(String form, int rgb) {
        return cached(new Key("fur", form, rgb, 0, 0), () -> {
            boolean ears = "HUMAN".equals(form);
            String file = ears ? "human/werewolf_ear_claws_0" : "BEAST".equals(form) ? "beast/beast_" + PATTERN_INDEX : "survivalist/survivalist_" + PATTERN_INDEX;
            int w = ears ? 64 : 128;
            int h = ears ? 32 : 64;
            ResourceLocation source = ResourceLocation.fromNamespaceAndPath("werewolves", "textures/entity/werewolf/" + file + ".png");
            try (NativeImage image = read(source)) {
                if (image.getWidth() != w || image.getHeight() != h) {
                    throw new IOException("not " + w + "x" + h + ": " + source);
                }
                int[] texture = new int[w * h];
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        texture[y * w + x] = argb(image.getPixelRGBA(x, y));
                    }
                }
                return Optional.of(register("wolf_fur", "fur|" + form + "|" + rgb, w, h, FurTint.tint(texture, rgb)));
            } catch (IOException | RuntimeException | LinkageError e) {
                SupernaturalBloodlines.LOGGER.warn("Werewolves: the {} fur could not be coloured ({}); its own skin is drawn", form, e.toString());
                return Optional.empty();
            }
        });
    }

    /** The colour on the eyes of this skin (found as {@code map}): a 64x64 mask for the head's front or, when the hat covers the eyes, the hat's. */
    public static Optional<ResourceLocation> skinEyes(ResourceLocation skin, FaceMap map, boolean onOverlay, WolfEyeColour.Colour colour) {
        return skinEyes(skin, map, onOverlay, colour, null);
    }

    /** The same, with the skin's pixels when Skin Layers 3D is loaded: the eyes also go on the hat's voxels in front of them. */
    public static Optional<ResourceLocation> skinEyes(ResourceLocation skin, FaceMap map, boolean onOverlay, WolfEyeColour.Colour colour, int[] skinPixels) {
        String shell = skinPixels == null ? "" : "|shell";
        return cached(new Key("skin_eyes", skin + "|" + map.eyes() + "|" + onOverlay + shell, colour.core(), colour.rim(), 0), () -> {
            try {
                return Optional.of(register("wolf_skin_eyes", skin + "|" + map.eyes() + "|" + onOverlay + "|" + colour + shell, 64, 64, net.ofatech.supernaturalbloodlines.core.raceform.SkinShell.withOuterCopy(FaceMask.glowEyes(map, onOverlay, colour.core()), skinPixels)));
            } catch (RuntimeException | LinkageError e) {
                SupernaturalBloodlines.LOGGER.warn("Werewolves: the eyes of the skin {} could not be painted ({}); none are drawn", skin, e.toString());
                return Optional.empty();
            }
        });
    }
}

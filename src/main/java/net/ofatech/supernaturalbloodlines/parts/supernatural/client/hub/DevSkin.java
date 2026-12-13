package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Development only ({@code -Dsupernaturalbloodlines.devshots.skin=low_eyes}, applied by {@code DevSkinMixin}): the owner's kind of skin for the dev screenshots, a
 * default skin whose head front has a dark fringe down to the forehead and eyes one row lower than Steve's, so a shot shows whether Vampirism's red eyes and our marks
 * sit on the skin's own eyes. Painted over a copy of Steve's skin, registered once under our own name.
 */
public final class DevSkin {
    /** The texture the local player is drawn with, or null when the dev skin is off. */
    public static volatile ResourceLocation texture;

    private static final int SKIN = 0xFFC69679;
    private static final int HAIR = 0xFF3C281E;
    private static final int WHITE = 0xFFEBEBEB;
    private static final int IRIS = 0xFF3246A0;
    private static final int MOUTH = 0xFF8C5A46;
    private static final int DARK = 0xFF0F0F0F;
    /** {@code skin=low_eyes_amber}: the same face with amber iris pixels, so a glow shot shows a colour (the owner's skin has dark ones). */
    private static final int AMBER = 0xFFD9A21A;
    /** Eyes two rows tall (rows 5 and 6), the white on the outside and a dark pixel on the inside, like the owner's skin. */
    private static final String[] FACE = {"HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "HHH..HHH", "........", ".wd..dw.", ".wd..dw.", "...mm..."};

    private DevSkin() {
    }

    static void beard(int rgb) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "dev/beard_" + rgb);
        if (id.equals(texture)) {
            return;
        }
        var mc = Minecraft.getInstance();
        try (var in = mc.getResourceManager().getResourceOrThrow(ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png")).open()) {
            NativeImage image = NativeImage.read(in);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 32; x++) {
                    image.setPixelRGBA(x + 32, y, 0);
                    if (y < 8 && x >= 8 && x < 16 || y >= 8 && (y < 10 || x >= 24 || (x < 8 || x >= 16) && y < 12)) {
                        image.setPixelRGBA(x, y, 0xFF000000 | (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16);
                    }
                }
            }
            mc.getTextureManager().register(id, new DynamicTexture(image));
            texture = id;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean wanted() {
        String skin = System.getProperty("supernaturalbloodlines.devshots.skin");
        return "low_eyes".equals(skin) || "low_eyes_amber".equals(skin) || skin != null && skin.startsWith("file:");
    }

    /** Makes the skin once, when asked for. {@code skin=file:<png>} draws the local player with that skin file as it is (a real player's skin). */
    public static void install() {
        if (!wanted() || texture != null) {
            return;
        }
        String skin = System.getProperty("supernaturalbloodlines.devshots.skin");
        try {
            if (skin.startsWith("file:")) {
                try (var in = new java.io.FileInputStream(skin.substring(5))) {
                    ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "dev/file_skin");
                    Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(NativeImage.read(in)));
                    texture = id;
                }
                return;
            }
            NativeImage image;
            try (var in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png")).open()) {
                image = NativeImage.read(in);
            }
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 8; x++) {
                    int argb = switch (FACE[y].charAt(x)) {
                        case 'H' -> HAIR;
                        case 'w' -> WHITE;
                        case 'b' -> IRIS;
                        case 'd' -> "low_eyes_amber".equals(System.getProperty("supernaturalbloodlines.devshots.skin")) ? AMBER : DARK;
                        case 'm' -> MOUTH;
                        default -> SKIN;
                    };
                    // the head front is x 8 to 15, y 8 to 15; its hat layer (x 40 to 47) is cleared so the fringe is not covered
                    image.setPixelRGBA(8 + x, 8 + y, argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF | 0xFF000000);
                    image.setPixelRGBA(40 + x, 8 + y, 0);
                }
            }
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "dev/low_eyes_skin");
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
            texture = id;
        } catch (IOException | RuntimeException e) {
            SupernaturalBloodlines.LOGGER.warn("DEVSHOTS: the low eyes skin could not be made ({})", e.toString());
        }
    }
}

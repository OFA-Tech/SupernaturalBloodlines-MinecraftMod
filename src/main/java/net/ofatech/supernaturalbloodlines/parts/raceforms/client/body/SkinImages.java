package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** Reads a loaded skin texture back from the GPU (render thread only): the one readback {@link GreySkins} and {@link FaceMaps} share. */
final class SkinImages {
    private static final int GL_TEXTURE_2D = 3553;
    private static final int GL_TEXTURE_WIDTH = 4096;
    private static final int GL_TEXTURE_HEIGHT = 4097;

    private SkinImages() {
    }

    /** The texture as an image the caller owns, or null when it has no size. */
    static NativeImage read(ResourceLocation skin) {
        Minecraft.getInstance().getTextureManager().getTexture(skin).bind();
        int w = GlStateManager._getTexLevelParameter(GL_TEXTURE_2D, 0, GL_TEXTURE_WIDTH);
        int h = GlStateManager._getTexLevelParameter(GL_TEXTURE_2D, 0, GL_TEXTURE_HEIGHT);
        if (w <= 0 || h <= 0) {
            return null;
        }
        NativeImage image = new NativeImage(w, h, false);
        image.downloadTexture(0, false);
        return image;
    }

    /** An ARGB pixel from the image's ABGR one. */
    static int argb(int abgr) {
        return abgr & 0xff00ff00 | (abgr & 0xff) << 16 | abgr >> 16 & 0xff;
    }
}

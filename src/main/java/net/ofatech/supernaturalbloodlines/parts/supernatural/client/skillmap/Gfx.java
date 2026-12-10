package net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.ofatech.supernaturalbloodlines.core.skillmap.Connector;
import org.joml.Matrix4f;

/**
 * Round shapes and straight lines for the map: filled discs, rings, arcs, thick lines, dashed lines, with an optional additive blend for glows. Adapted from Infinity
 * Stones (StoneTreeScreen), used with the co-founder's permission. The positions are in the current pose's space, so a caller with the identity pose passes screen pixels.
 */
final class Gfx {
    private static boolean additiveBlend;

    private Gfx() {
    }

    static void additive(boolean on) {
        additiveBlend = on;
    }

    static int argb(int alpha, int rgb, float k) {
        return (Mth.clamp((int) (alpha * k), 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    static int darken(int c, float f) {
        return ((int) (((c >> 16) & 255) * f) << 16) | ((int) (((c >> 8) & 255) * f) << 8) | (int) ((c & 255) * f);
    }

    static int lighten(int c, float f) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return ((int) (r + (255 - r) * f) << 16) | ((int) (g + (255 - g) * f) << 8) | (int) (b + (255 - b) * f);
    }

    static void disc(GuiGraphics g, float x, float y, float r, int argb) {
        arc(g, x, y, 0, r, 0, Mth.TWO_PI, argb);
    }

    static void ring(GuiGraphics g, float x, float y, float rIn, float rOut, int argb) {
        arc(g, x, y, rIn, rOut, 0, Mth.TWO_PI, argb);
    }

    static void arc(GuiGraphics g, float cx, float cy, float rIn, float rOut, float a0, float a1, int argb) {
        if ((argb >>> 24) == 0 || rOut <= rIn) {
            return;
        }
        Matrix4f m = g.pose().last().pose();
        int steps = Math.max(3, Math.min(64, (int) Math.ceil((a1 - a0) * Math.max(4, rOut) / 6F)));
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < steps; i++) {
            float t0 = a0 + (a1 - a0) * i / steps, t1 = a0 + (a1 - a0) * (i + 1) / steps;
            float c0 = Mth.cos(t0), s0 = Mth.sin(t0), c1 = Mth.cos(t1), s1 = Mth.sin(t1);
            bb.addVertex(m, cx + c0 * rIn, cy + s0 * rIn, 0).setColor(argb);
            bb.addVertex(m, cx + c0 * rOut, cy + s0 * rOut, 0).setColor(argb);
            bb.addVertex(m, cx + c1 * rOut, cy + s1 * rOut, 0).setColor(argb);
            bb.addVertex(m, cx + c0 * rIn, cy + s0 * rIn, 0).setColor(argb);
            bb.addVertex(m, cx + c1 * rOut, cy + s1 * rOut, 0).setColor(argb);
            bb.addVertex(m, cx + c1 * rIn, cy + s1 * rIn, 0).setColor(argb);
        }
        draw(bb);
    }

    static void line(GuiGraphics g, float x0, float y0, float x1, float y1, float w, int argb) {
        float dx = x1 - x0, dy = y1 - y0, len = Mth.sqrt(dx * dx + dy * dy);
        if (len < 0.01F || (argb >>> 24) == 0) {
            return;
        }
        float nx = -dy / len * w / 2, ny = dx / len * w / 2;
        Matrix4f m = g.pose().last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        bb.addVertex(m, x0 + nx, y0 + ny, 0).setColor(argb);
        bb.addVertex(m, x1 + nx, y1 + ny, 0).setColor(argb);
        bb.addVertex(m, x1 - nx, y1 - ny, 0).setColor(argb);
        bb.addVertex(m, x0 + nx, y0 + ny, 0).setColor(argb);
        bb.addVertex(m, x1 - nx, y1 - ny, 0).setColor(argb);
        bb.addVertex(m, x0 - nx, y0 - ny, 0).setColor(argb);
        draw(bb);
    }

    static void dashed(GuiGraphics g, float x0, float y0, float x1, float y1, float w, int argb, long time) {
        float len = Mth.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0));
        if (len < 1) {
            return;
        }
        for (double[] d : Connector.dashes(len, 6, 5, (time / 40.0))) {
            line(g, Mth.lerp((float) d[0] / len, x0, x1), Mth.lerp((float) d[0] / len, y0, y1), Mth.lerp((float) d[1] / len, x0, x1), Mth.lerp((float) d[1] / len, y0, y1), w, argb);
        }
    }

    private static void draw(BufferBuilder bb) {
        RenderSystem.enableBlend();
        if (additiveBlend) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(bb.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}

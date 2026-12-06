package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.ofatech.supernaturalbloodlines.core.raceform.Tint;

/**
 * Draws a creature copy in another colour: every vertex colour it writes is multiplied by the tint. The copy is drawn by its own renderer, which knows
 * nothing of this, so the buffers it writes to are wrapped.
 */
public final class TintedBuffers implements MultiBufferSource {
    private final MultiBufferSource delegate;
    private final int rgb;

    public TintedBuffers(MultiBufferSource delegate, int rgb) {
        this.delegate = delegate;
        this.rgb = rgb;
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return new Tinted(delegate.getBuffer(type), rgb);
    }

    private record Tinted(VertexConsumer out, int rgb) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            out.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            int c = Tint.multiply(a << 24 | r << 16 | g << 8 | b, rgb);
            out.setColor(c >> 16 & 0xff, c >> 8 & 0xff, c & 0xff, c >>> 24);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            out.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            out.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            out.setNormal(x, y, z);
            return this;
        }
    }
}

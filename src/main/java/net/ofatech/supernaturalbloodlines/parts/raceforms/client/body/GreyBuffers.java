package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Hands the player renderer the greyed copy of the skin: a request for any of the render types the skin is drawn with (body, overlay layers, first-person
 * arm) is answered with the same type on the greyed texture. Everything else (armour, cape, held items, our pieces) passes through unchanged.
 */
final class GreyBuffers implements MultiBufferSource {
    private final MultiBufferSource delegate;
    private final Map<RenderType, RenderType> swap = new HashMap<>();

    GreyBuffers(MultiBufferSource delegate, ResourceLocation skin, ResourceLocation grey) {
        this.delegate = delegate;
        for (Function<ResourceLocation, RenderType> type : java.util.List.<Function<ResourceLocation, RenderType>>of(RenderType::entityCutoutNoCull,
                RenderType::entityTranslucent, RenderType::entityTranslucentCull, RenderType::entitySolid, RenderType::entityCutout)) {
            swap.put(type.apply(skin), type.apply(grey));
        }
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        return delegate.getBuffer(swap.getOrDefault(type, type));
    }
}

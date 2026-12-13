package net.ofatech.supernaturalbloodlines.shared.client;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.ofatech.supernaturalbloodlines.core.tint.CoreTint;

public final class TintProperties {
    private TintProperties() {}

    public static void register(TagsUpdatedEvent event) {
        if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.CLIENT_PACKET_RECEIVED) return;
        for (var item : BuiltInRegistries.ITEM.getTagOrEmpty(CoreTint.TINTABLE)) {
            ItemProperties.register(item.value(), CoreTint.TINT.getId(), (stack, level, entity, seed) -> {
                var dye = stack.get(CoreTint.TINT.get());
                return dye == null ? 0f : (dye.getId() + 1) / 17f;
            });
        }
    }
}

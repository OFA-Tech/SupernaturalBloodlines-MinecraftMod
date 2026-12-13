package net.ofatech.supernaturalbloodlines.parts.artifacts;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.ResurrectionRingItem;

final class MetalProperty {
    private MetalProperty() {}

    // TODO Task 1 (ArtifactItems.METAL): replace this adapter with (ArtifactItems.metal(stack).ordinal() + 1) / 5f.
    static float value(ItemStack stack) {
        var metal = BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "metal"));
        return index(metal == null ? null : (Enum<?>) stack.get(metal), stack.getItem() instanceof ResurrectionRingItem);
    }

    static float index(Enum<?> metal, boolean resurrection) {
        if (metal == null) return resurrection ? 0.8f : 0.2f;
        return (metal.ordinal() + 1) / 5f;
    }
}

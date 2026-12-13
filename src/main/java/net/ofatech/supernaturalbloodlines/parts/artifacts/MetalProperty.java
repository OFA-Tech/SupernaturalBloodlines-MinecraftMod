package net.ofatech.supernaturalbloodlines.parts.artifacts;

import net.minecraft.world.item.ItemStack;

final class MetalProperty {
    private MetalProperty() {}

    static float value(ItemStack stack) {
        return (ArtifactItems.metal(stack).ordinal() + 1) / 5f;
    }
}

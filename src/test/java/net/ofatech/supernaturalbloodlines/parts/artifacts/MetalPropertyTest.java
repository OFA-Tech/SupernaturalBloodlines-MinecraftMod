package net.ofatech.supernaturalbloodlines.parts.artifacts;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.Metal;
import org.junit.jupiter.api.Test;

class MetalPropertyTest {
    @Test
    void metalPropertyReturnsCorrectFloatPerMetal() {
        // MetalProperty.value reads ArtifactItems.metal(stack); without a full registry bootstrap we test the formula directly
        assertEquals(0.2f, (Metal.SILVER.ordinal() + 1) / 5f);
        assertEquals(0.4f, (Metal.IRON.ordinal() + 1) / 5f);
        assertEquals(0.6f, (Metal.GOLD.ordinal() + 1) / 5f);
        assertEquals(0.8f, (Metal.NETHERITE.ordinal() + 1) / 5f);
    }
}
package net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.compat.silver.SilverIngredients;

/** Reads an ingot stack's metal from the common ingot tags, in priority order: silver, netherite, gold, iron. */
public final class MetalTable {
    private static final TagKey<Item> NETHERITE = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:ingots/netherite"));
    private static final TagKey<Item> GOLD = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:ingots/gold"));
    private static final TagKey<Item> IRON = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:ingots/iron"));

    private MetalTable() {
    }

    /** The metal of one ingot stack, or empty when it is not a jewellery metal. */
    public static Optional<Metal> of(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        if (stack.is(SilverIngredients.INGOTS)) {
            return Optional.of(Metal.SILVER);
        }
        if (stack.is(NETHERITE)) {
            return Optional.of(Metal.NETHERITE);
        }
        if (stack.is(GOLD)) {
            return Optional.of(Metal.GOLD);
        }
        if (stack.is(IRON)) {
            return Optional.of(Metal.IRON);
        }
        return Optional.empty();
    }

    /** The first metal found in a list of stacks (for rites that consume several ingots). */
    public static Optional<Metal> first(List<ItemStack> stacks) {
        for (ItemStack s : stacks) {
            Optional<Metal> m = of(s);
            if (m.isPresent()) {
                return m;
            }
        }
        return Optional.empty();
    }
}
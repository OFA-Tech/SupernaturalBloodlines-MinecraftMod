package net.ofatech.supernaturalbloodlines.core.tint;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public final class TintDyeRecipe extends CustomRecipe {
    public TintDyeRecipe(CraftingBookCategory category) {
        super(category);
    }

    private record Pair(ItemStack target, DyeColor colour) {}

    private static Pair ingredients(CraftingInput input) {
        if (input.ingredientCount() != 2) return null;
        ItemStack target = ItemStack.EMPTY;
        DyeColor colour = null;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) continue;
            if (stack.is(CoreTint.TINTABLE)) target = stack;
            else colour = DyeColor.getColor(stack);
        }
        return target.isEmpty() || colour == null ? null : new Pair(target, colour);
    }

    @Override public boolean matches(CraftingInput input, Level level) {
        return ingredients(input) != null;
    }

    @Override public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Pair pair = ingredients(input);
        if (pair == null) return ItemStack.EMPTY;
        ItemStack result = pair.target().copyWithCount(1);
        result.set(CoreTint.TINT.get(), pair.colour());
        return result;
    }

    @Override public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        // Dragon blood normally returns glass, but the dyed result still contains the bottle.
        var remaining = super.getRemainingItems(input);
        for (int i = 0; i < input.size(); i++) {
            if (input.getItem(i).is(CoreTint.TINTABLE)) remaining.set(i, ItemStack.EMPTY);
        }
        return remaining;
    }

    @Override public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override public RecipeSerializer<?> getSerializer() {
        return CoreTint.DYE.get();
    }
}

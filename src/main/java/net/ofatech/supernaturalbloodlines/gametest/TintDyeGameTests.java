package net.ofatech.supernaturalbloodlines.gametest;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

@GameTestHolder(SupernaturalBloodlines.MODID)
@PrefixGameTestTemplate(false)
public final class TintDyeGameTests {
    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path);
    }

    @GameTest(template = "empty")
    public static void dyeSetsTint(GameTestHelper helper) {
        var level = helper.getLevel();
        var tint = BuiltInRegistries.DATA_COMPONENT_TYPE.get(id("tint"));
        helper.assertTrue(tint != null, "tint component missing");
        for (String path : List.of("spirit_contract_fire", "vampire_blood", "dragon_blood")) {
            var item = BuiltInRegistries.ITEM.getOptional(id(path));
            if (item.isEmpty() && !path.equals("spirit_contract_fire")) continue;
            var stack = new ItemStack(item.orElseThrow());
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("kept"));
            for (var dye : DyeColor.values()) {
                var input = CraftingInput.of(2, 1, List.of(new ItemStack(DyeItem.byColor(dye)), stack));
                var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
                helper.assertTrue(recipe.id().equals(id("tint_dye")), "wrong dye recipe");
                var result = recipe.value().assemble(input, level.registryAccess());
                helper.assertTrue(result.is(stack.getItem()) && result.getCount() == 1 && result.get(tint) == dye, path + " " + dye);
                helper.assertTrue(result.getHoverName().getString().equals("kept") && stack.get(tint) != dye, "lost name or modified input");
                helper.assertTrue(recipe.value().getRemainingItems(input).get(1).isEmpty(), "returned an extra bottle");
                stack = result;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nonTintableRefused(GameTestHelper helper) {
        var level = helper.getLevel();
        var ring = new ItemStack(BuiltInRegistries.ITEM.getOptional(id("sun_ring")).orElse(Items.STICK));
        var dye = new ItemStack(Items.RED_DYE);
        var contract = new ItemStack(BuiltInRegistries.ITEM.get(id("spirit_contract_fire")));
        for (var items : List.of(List.of(ring, dye), List.of(contract, dye, dye), List.of(contract, contract, dye))) {
            var input = CraftingInput.of(items.size(), 1, items);
            helper.assertTrue(level.getRecipeManager().getRecipesFor(RecipeType.CRAFTING, input, level).stream()
                    .noneMatch(holder -> holder.id().equals(id("tint_dye"))), "invalid tint inputs accepted");
        }
        helper.succeed();
    }
}

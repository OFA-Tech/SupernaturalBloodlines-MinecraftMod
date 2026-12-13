package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.compat.silver.SilverIngredients;
import net.ofatech.supernaturalbloodlines.compat.silver.SilverTestTag;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.Metal;

/** Task 5: jewellery recipes take the metal from the ingot and refuse mixed metals. */
@PrefixGameTestTemplate(false)
public final class JewelleryRecipeGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private JewelleryRecipeGameTests() {
    }

    private static CraftingInput grid3x3(ItemStack... slots) {
        List<ItemStack> list = new ArrayList<>(9);
        for (ItemStack s : slots) {
            list.add(s == null ? ItemStack.EMPTY : s);
        }
        return CraftingInput.of(3, 3, list);
    }

    private static ItemStack craft(GameTestHelper helper, CraftingInput input) {
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(RecipeHolder::value)
                .map((CraftingRecipe r) -> r.assemble(input, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void ingotDecidesMetal(GameTestHelper helper) {
        // Pattern: " M ", "MSM", " M " → indices 0-8: E G E / G L G / E G E
        CraftingInput input = grid3x3(
                null, new ItemStack(Items.GOLD_INGOT), null,
                new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.LAPIS_LAZULI), new ItemStack(Items.GOLD_INGOT),
                null, new ItemStack(Items.GOLD_INGOT), null);
        var result = craft(helper, input);
        helper.assertTrue(!result.isEmpty(), "sun_ring recipe did not match gold+lapis");
        helper.assertTrue(result.is(ArtifactItems.SUN_RING.get()), "wrong result item");
        helper.assertTrue(ArtifactItems.metal(result) == Metal.GOLD, "expected GOLD metal, got " + ArtifactItems.metal(result));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void silverTagIngotMakesSilver(GameTestHelper helper) {
        try (SilverTestTag tag = SilverTestTag.add(SilverIngredients.INGOTS, Items.COPPER_INGOT)) {
            CraftingInput input = grid3x3(
                    null, new ItemStack(Items.COPPER_INGOT), null,
                    new ItemStack(Items.COPPER_INGOT), new ItemStack(Items.LAPIS_LAZULI), new ItemStack(Items.COPPER_INGOT),
                    null, new ItemStack(Items.COPPER_INGOT), null);
            var result = craft(helper, input);
            helper.assertTrue(!result.isEmpty(), "sun_ring recipe did not match copper(under silver tag)+lapis");
            helper.assertTrue(ArtifactItems.metal(result) == Metal.SILVER, "expected SILVER metal from tagged copper");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void mixedMetalsMakeNothing(GameTestHelper helper) {
        // 3 gold + 1 iron in M slots → should NOT match
        CraftingInput input = grid3x3(
                null, new ItemStack(Items.GOLD_INGOT), null,
                new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.LAPIS_LAZULI), new ItemStack(Items.GOLD_INGOT),
                null, new ItemStack(Items.IRON_INGOT), null);
        var result = craft(helper, input);
        helper.assertTrue(result.isEmpty(), "mixed metals should not produce a result");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void kyaniteRecipe(GameTestHelper helper) {
        // Pattern: "AOA", "ALA", "AOA"
        CraftingInput input = grid3x3(
                new ItemStack(Items.AMETHYST_SHARD), new ItemStack(Items.OBSIDIAN), new ItemStack(Items.AMETHYST_SHARD),
                new ItemStack(Items.OBSIDIAN), new ItemStack(Items.LAPIS_LAZULI), new ItemStack(Items.OBSIDIAN),
                new ItemStack(Items.AMETHYST_SHARD), new ItemStack(Items.OBSIDIAN), new ItemStack(Items.AMETHYST_SHARD));
        var result = craft(helper, input);
        helper.assertTrue(!result.isEmpty(), "black_kyanite recipe did not match");
        helper.assertTrue(result.is(ArtifactItems.BLACK_KYANITE.get()), "wrong result for black_kyanite recipe");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void kyaniteLootModifierLoads(GameTestHelper helper) {
        var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                        ResourceLocation.fromNamespaceAndPath(NS, "chests/black_kyanite")));
        helper.assertTrue(table != null, "black_kyanite loot table not loaded");
        helper.succeed();
    }
}
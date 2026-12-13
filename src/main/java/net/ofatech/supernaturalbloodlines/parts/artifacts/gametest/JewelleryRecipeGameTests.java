package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.compat.silver.SilverIngredients;
import net.ofatech.supernaturalbloodlines.compat.silver.SilverTestTag;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.JewelleryTags;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.Metal;

/** Task 5: jewellery recipes take the metal from the ingot and refuse mixed metals; black kyanite comes from its recipe and from four structure chests. */
@PrefixGameTestTemplate(false)
public final class JewelleryRecipeGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final List<String> KYANITE_CHESTS = List.of("ancient_city", "stronghold_library", "woodland_mansion", "bastion_treasure");

    private JewelleryRecipeGameTests() {
    }

    private static CraftingInput grid3x3(ItemStack... slots) {
        List<ItemStack> list = new ArrayList<>(9);
        for (ItemStack s : slots) {
            list.add(s == null ? ItemStack.EMPTY : s);
        }
        return CraftingInput.of(3, 3, list);
    }

    private static CraftingInput ring(Item metal, Item stone) {
        return grid3x3(null, new ItemStack(metal), null, new ItemStack(metal), new ItemStack(stone), new ItemStack(metal), null, new ItemStack(metal), null);
    }

    private static ItemStack craft(GameTestHelper helper, CraftingInput input) {
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(RecipeHolder::value)
                .map((CraftingRecipe r) -> r.assemble(input, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    /**
     * The recipe decoded again from its shipped JSON, as a reload does. A loaded recipe's ingredients keep the tag contents they first read (Ingredient caches its
     * stacks), so a test that changes a tag at runtime must read the recipe after the change, the way the game reads it after the pack's tags.
     */
    private static Recipe<?> reread(GameTestHelper helper, String path) throws Exception {
        var res = helper.getLevel().getServer().getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath(NS, "recipe/" + path + ".json")).orElseThrow();
        try (Reader reader = res.openAsReader()) {
            return Recipe.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, helper.getLevel().registryAccess()), JsonParser.parseReader(reader)).getOrThrow();
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void ingotDecidesMetal(GameTestHelper helper) {
        ItemStack result = craft(helper, ring(Items.GOLD_INGOT, Items.LAPIS_LAZULI));
        helper.assertTrue(result.is(ArtifactItems.SUN_RING.get()), "gold + lapis did not make a Sun Ring: " + result);
        helper.assertTrue(ArtifactItems.metal(result) == Metal.GOLD, "expected GOLD metal, got " + ArtifactItems.metal(result));
        helper.assertTrue(!result.has(ArtifactItems.BOUND_TO.get()), "a table-made ring is bound");
        ItemStack iron = craft(helper, ring(Items.IRON_INGOT, Items.LAPIS_LAZULI));
        helper.assertTrue(iron.is(ArtifactItems.SUN_RING.get()) && ArtifactItems.metal(iron) == Metal.IRON, "iron + lapis did not make an iron Sun Ring: " + iron);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void silverTagIngotMakesSilver(GameTestHelper helper) throws Exception {
        // copper made a silver ingot the way a pack does it: in silver_ingots, and so (after flattening) in jewellery_metals that includes it
        try (SilverTestTag tag = SilverTestTag.add(Items.COPPER_INGOT, List.of(SilverIngredients.INGOTS, JewelleryTags.METALS))) {
            Recipe<?> recipe = reread(helper, "sun_ring");
            CraftingInput input = ring(Items.COPPER_INGOT, Items.LAPIS_LAZULI);
            helper.assertTrue(recipe instanceof CraftingRecipe c && c.matches(input, helper.getLevel()), "the Sun Ring recipe did not take copper marked as silver");
            ItemStack result = ((CraftingRecipe) recipe).assemble(input, helper.getLevel().registryAccess());
            helper.assertTrue(ArtifactItems.metal(result) == Metal.SILVER, "expected SILVER metal from tagged copper, got " + ArtifactItems.metal(result));
        }
        // control: once the tags are back, copper is no metal
        helper.assertTrue(!((CraftingRecipe) reread(helper, "sun_ring")).matches(ring(Items.COPPER_INGOT, Items.LAPIS_LAZULI), helper.getLevel()), "control: plain copper made a ring");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void mixedMetalsMakeNothing(GameTestHelper helper) {
        CraftingInput input = grid3x3(
                null, new ItemStack(Items.GOLD_INGOT), null,
                new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.LAPIS_LAZULI), new ItemStack(Items.GOLD_INGOT),
                null, new ItemStack(Items.IRON_INGOT), null);
        helper.assertTrue(craft(helper, input).isEmpty(), "mixed metals produced a ring");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void moonPiecesUseBlackKyanite(GameTestHelper helper) {
        if (ArtifactItems.MOON_RING == null) {
            helper.succeed();
            return;
        }
        ItemStack ring = craft(helper, ring(Items.GOLD_INGOT, ArtifactItems.BLACK_KYANITE.get()));
        helper.assertTrue(ring.is(ArtifactItems.MOON_RING.get()) && ArtifactItems.metal(ring) == Metal.GOLD, "gold + black kyanite did not make a gold Moon Ring: " + ring);
        ItemStack bracelet = craft(helper, CraftingInput.of(3, 2, List.of(new ItemStack(Items.IRON_INGOT), new ItemStack(ArtifactItems.BLACK_KYANITE.get()),
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.STRING), ItemStack.EMPTY, new ItemStack(Items.STRING))));
        helper.assertTrue(bracelet.is(ArtifactItems.MOON_BRACELET.get()) && ArtifactItems.metal(bracelet) == Metal.IRON, "iron + black kyanite did not make an iron Moon Bracelet: " + bracelet);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void kyaniteRecipe(GameTestHelper helper) {
        CraftingInput input = grid3x3(
                new ItemStack(Items.AMETHYST_SHARD), new ItemStack(Items.OBSIDIAN), new ItemStack(Items.AMETHYST_SHARD),
                new ItemStack(Items.OBSIDIAN), new ItemStack(Items.LAPIS_LAZULI), new ItemStack(Items.OBSIDIAN),
                new ItemStack(Items.AMETHYST_SHARD), new ItemStack(Items.OBSIDIAN), new ItemStack(Items.AMETHYST_SHARD));
        ItemStack result = craft(helper, input);
        helper.assertTrue(result.is(ArtifactItems.BLACK_KYANITE.get()), "4 amethyst + 4 obsidian + lapis did not make black kyanite: " + result);
        helper.succeed();
    }

    /**
     * What JEI needs to list a crafting recipe (JEI 19.64 CategoryRecipeValidator): not special, an output, and no ingredient whose items are empty. An ingredient
     * naming a tag nobody fills (the old {@code c:obsidian}, the missing {@code black_kyanite} tag) is such an "invalid input", and JEI skips the whole recipe.
     */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyJewelleryRecipeIsWholeForJei(GameTestHelper helper) {
        int seen = 0;
        for (RecipeHolder<CraftingRecipe> holder : helper.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            CraftingRecipe r = holder.value();
            ItemStack out = r.getResultItem(helper.getLevel().registryAccess());
            if (!out.is(JewelleryTags.ALL) && !out.is(ArtifactItems.BLACK_KYANITE.get())) {
                continue;
            }
            if (!holder.id().getNamespace().equals(NS)) {
                continue;
            }
            seen++;
            helper.assertTrue(!r.isSpecial(), holder.id() + " is special, JEI does not list it");
            for (Ingredient ing : r.getIngredients()) {
                helper.assertTrue(ing == Ingredient.EMPTY || ing.getItems().length > 0, holder.id() + " has a slot with nothing in it (an empty tag): JEI hides it");
            }
        }
        // sun, vervain: ring, necklace, bracelet; moon too with Werewolves; black kyanite
        int expected = 7 + (ArtifactItems.MOON_RING != null ? 3 : 0);
        helper.assertTrue(seen == expected, "expected " + expected + " jewellery recipes, found " + seen);
        helper.succeed();
    }

    /** The four structure chests sometimes hold 1 or 2 black kyanite through the loot modifiers, and most of the time do not (a rare find, not every chest). */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void kyaniteLootModifierLoads(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        LootParams params = new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.ORIGIN, helper.absoluteVec(BlockPos.ZERO.getCenter()))
                .create(LootContextParamSets.CHEST);
        for (String chest : KYANITE_CHESTS) {
            LootTable table = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace("chests/" + chest)));
            helper.assertTrue(table != LootTable.EMPTY, "setup: minecraft:chests/" + chest + " is not loaded");
            int with = 0;
            int most = 0;
            for (long seed = 0; seed < 200; seed++) {
                int count = table.getRandomItems(params, seed).stream().filter(s -> s.is(ArtifactItems.BLACK_KYANITE.get())).mapToInt(ItemStack::getCount).sum();
                with += count > 0 ? 1 : 0;
                most = Math.max(most, count);
            }
            helper.assertTrue(with > 0, "minecraft:chests/" + chest + " never held black kyanite in 200 rolls: the loot modifier did not load");
            helper.assertTrue(with < 100, "minecraft:chests/" + chest + " held black kyanite in " + with + " of 200 rolls: not a rare find");
            helper.assertTrue(most <= 2, "minecraft:chests/" + chest + " held " + most + " black kyanite in one chest (1 or 2 expected)");
        }
        helper.succeed();
    }
}

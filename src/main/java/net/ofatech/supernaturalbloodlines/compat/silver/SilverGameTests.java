package net.ofatech.supernaturalbloodlines.compat.silver;

import java.util.ArrayList;
import java.util.List;
import net.favouriteless.enchanted.common.enchanted.circle_magic.RiteType;
import net.favouriteless.enchanted.common.recipes.SpinningRecipe;
import net.favouriteless.enchanted.common.recipes.recipe_inputs.ListInput;
import net.favouriteless.enchanted.common.util.ItemUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.gametest.RiteTestSupport;

/**
 * The pack's AlmostUnified turns silver into another mod's ingot, so every rite (and the spinning wheel) that names the Werewolves silver must take any item of
 * our silver tags. The silver is a copper ingot or nugget that only the tag names, so this passes on the tag and not on the item. Registered by
 * {@link net.ofatech.supernaturalbloodlines.compat.CompatGameTests} when Enchanted and Werewolves are both loaded.
 */
@PrefixGameTestTemplate(false)
public final class SilverGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final List<String> RITES = List.of("silver_moon", "ward_of_the_moon", "coven_moon_ring", "alpha_trial", "werewolf_brother");

    private SilverGameTests() {
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static boolean takes(ItemStack have, ItemStack need) {
        return ItemUtils.isSameItemPartial(have, need);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anIngotOfAnotherModTakesTheWerewolvesIngotsPlace(GameTestHelper helper) {
        ItemStack need = new ItemStack(item("werewolves:silver_ingot"), 2);
        ItemStack copper = new ItemStack(Items.COPPER_INGOT);
        helper.assertTrue(!takes(copper, need), "an ingot outside the silver tag was taken for silver");
        try (SilverTestTag tag = SilverTestTag.add(SilverIngredients.INGOTS, Items.COPPER_INGOT)) {
            helper.assertTrue(takes(copper, need), "an ingot of the silver tag is not taken for the Werewolves ingot");
            helper.assertTrue(takes(new ItemStack(item("werewolves:silver_ingot")), need), "the Werewolves ingot itself is no longer taken");
            helper.assertTrue(!takes(new ItemStack(Items.IRON_INGOT), need), "an iron ingot was taken for silver");
            helper.assertTrue(!takes(new ItemStack(Items.IRON_NUGGET), need), "a nugget was taken for an ingot");
        }
        helper.assertTrue(!takes(copper, need), "the silver tag was left changed");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aNuggetOfAnotherModTakesTheWerewolvesNuggetsPlace(GameTestHelper helper) {
        ItemStack need = new ItemStack(item("werewolves:silver_nugget"));
        try (SilverTestTag tag = SilverTestTag.add(SilverIngredients.NUGGETS, Items.IRON_NUGGET)) {
            helper.assertTrue(takes(new ItemStack(Items.IRON_NUGGET), need), "a nugget of the silver tag is not taken for the Werewolves nugget");
            helper.assertTrue(!takes(new ItemStack(Items.COPPER_INGOT), need), "an ingot was taken for a nugget");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyRiteThatAsksForSilverTakesTheTagOnly(GameTestHelper helper) {
        int silvers = 0;
        try (SilverTestTag ingots = SilverTestTag.add(SilverIngredients.INGOTS, Items.COPPER_INGOT);
             SilverTestTag nuggets = SilverTestTag.add(SilverIngredients.NUGGETS, Items.IRON_NUGGET)) {
            for (String path : RITES) {
                RiteType type = RiteTestSupport.type(helper, path);
                if (type == null) {
                    continue; // its part is off in this set
                }
                for (ItemStack need : type.getItems()) {
                    String id = BuiltInRegistries.ITEM.getKey(need.getItem()).toString();
                    if (id.equals("werewolves:silver_ingot")) {
                        silvers++;
                        helper.assertTrue(takes(new ItemStack(Items.COPPER_INGOT, need.getCount()), need), path + " does not take an ingot of the silver tag");
                    } else if (id.equals("werewolves:silver_nugget")) {
                        silvers++;
                        helper.assertTrue(takes(new ItemStack(Items.IRON_NUGGET, need.getCount()), need), path + " does not take a nugget of the silver tag");
                    } else {
                        helper.assertTrue(!takes(new ItemStack(Items.COPPER_INGOT), need) && !takes(new ItemStack(Items.IRON_NUGGET), need), path + " takes silver for " + id);
                    }
                }
            }
        }
        helper.assertTrue(silvers > 0, "no rite of ours asks for silver in this set");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theSilverPoppetTakesTheTagOnTheSpinningWheel(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(NS, "spinning/silver_poppet"));
        if (recipe.isEmpty()) {
            helper.succeed(); // the curses part is off in this set
            return;
        }
        SpinningRecipe wheel = (SpinningRecipe) recipe.get().value();
        List<ItemStack> inputs = new ArrayList<>(wheel.getInputs());
        ItemStack main = inputs.get(0).copy();
        ItemStack paste = inputs.get(1).copy();
        helper.assertTrue(!wheel.matches(ListInput.of(main, paste, new ItemStack(Items.COPPER_INGOT)), helper.getLevel()), "copper made a silver poppet");
        try (SilverTestTag tag = SilverTestTag.add(SilverIngredients.INGOTS, Items.COPPER_INGOT)) {
            helper.assertTrue(wheel.matches(ListInput.of(main, paste, new ItemStack(Items.COPPER_INGOT)), helper.getLevel()), "an ingot of the silver tag does not spin a silver poppet");
        }
        helper.succeed();
    }
}

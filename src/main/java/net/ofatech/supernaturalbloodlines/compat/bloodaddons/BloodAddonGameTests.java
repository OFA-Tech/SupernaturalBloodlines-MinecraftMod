package net.ofatech.supernaturalbloodlines.compat.bloodaddons;

import de.teamlapen.vampirism.api.VampirismRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.shared.tags.OurTags;

@PrefixGameTestTemplate(false)
public final class BloodAddonGameTests {
    private static final String ORGANS = "create_vampirism:vampire/organs_to_blood_line/";
    private static final String VAMPIRE = "vampire/";
    private static final String HUNTER = "hunter/holy_water_automation/";

    private BloodAddonGameTests() {
    }

    @GameTest(batch = "blood_addon_interop", template = "empty", templateNamespace = SupernaturalBloodlines.MODID)
    public static void createProcessesHumanoidLiversAndTheyStayLivers(GameTestHelper helper) throws ReflectiveOperationException {
        var recipes = helper.getLevel().getRecipeManager();
        var compacting = recipes.byKey(ResourceLocation.parse(ORGANS + "liver_to_blood")).orElseThrow().value();
        var animalCompacting = recipes.byKey(ResourceLocation.parse(ORGANS + "animal_liver_to_blood")).orElseThrow().value();
        var assembly = recipes.byKey(ResourceLocation.parse(ORGANS + "bitems_to_bmass")).orElseThrow().value();
        Ingredient humanoid = compacting.getIngredients().getFirst();
        Ingredient animal = animalCompacting.getIngredients().getFirst();
        Ingredient organs = (Ingredient) assembly.getClass().getMethod("getIngredient").invoke(assembly);
        ItemStack createLiver = item("create_vampirism:liver");
        ItemStack animalLiver = item("create_vampirism:animal_liver");
        helper.assertTrue(humanoid.test(createLiver) && organs.test(createLiver), "Create liver no longer processes");
        helper.assertTrue(!humanoid.test(animalLiver) && animal.test(animalLiver) && organs.test(animalLiver), "animal liver has the wrong recipe");
        helper.assertTrue(!humanoid.test(item("vampirism:human_heart")), "human heart matched the humanoid liver recipe");
        helper.assertTrue(createLiver.is(OurTags.LIVERS) && animalLiver.is(OurTags.LIVERS), "a Create liver is not a liver for a hybrid type (owner 2026-12-17)");
        if (ModList.get().isLoaded("werewolves")) {
            ItemStack werewolfLiver = item("werewolves:liver");
            helper.assertTrue(humanoid.test(werewolfLiver) && organs.test(werewolfLiver), "Werewolves liver did not match both Create processing inputs");
            helper.assertTrue(!animal.test(werewolfLiver) && werewolfLiver.is(OurTags.LIVERS), "Werewolves liver lost its original food classification");
        }
        // Create is runtime-only here; verify the actual loaded fluid result of its compacting recipe.
        var fluids = (java.util.List<?>) compacting.getClass().getMethod("getFluidResults").invoke(compacting);
        FluidStack result = (FluidStack) fluids.getFirst();
        helper.assertTrue(result.getFluid() == BuiltInRegistries.FLUID.get(ResourceLocation.parse("vampirism:blood"))
                && result.getAmount() == 180, "compacting changed the blood output: " + result);
        helper.succeed();
    }

    private static ItemStack item(String id) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        if (stack.isEmpty()) {
            throw new IllegalStateException("Missing item " + id);
        }
        return stack;
    }

    @GameTest(batch = "blood_addon_interop", template = "empty", templateNamespace = SupernaturalBloodlines.MODID)
    public static void cutMeatRecipesKeepTheirProcessingStepsAndBloodYield(GameTestHelper helper) throws ReflectiveOperationException {
        String meat = VAMPIRE + "arm_leg_line/";
        checkCompacting(helper, meat + "cut_meat_to_blood", "create_vampirism:cut_meat", 150);
        checkCompacting(helper, meat + "compressed_meat_to_blood", "create_vampirism:compressed_cut_meat", 680);
        checkAssembly(helper, meat + "cut_meat_to_processed_cut_meat", "create_vampirism:cut_meat",
                "create_vampirism:cut_meat", "create_vampirism:processed_cut_meat", 1, 3, 0.8f);
        helper.succeed();
    }

    @GameTest(batch = "blood_addon_interop", template = "empty", templateNamespace = SupernaturalBloodlines.MODID)
    public static void bloodInfusionKeepsItsFluidCostAndMakesTheBlasterAmmoInput(GameTestHelper helper) throws ReflectiveOperationException {
        checkMixing(helper, VAMPIRE + "iron_ingot_to_blood_infused_ingot", "minecraft:iron_ingot",
                "vampirism:blood", 250, "vampirism:blood_infused_iron_ingot");
        var ammo = recipe(helper, VAMPIRE + "weapons/vampire_ammo");
        helper.assertTrue(ammo.getIngredients().stream().anyMatch(i -> i.test(item("vampirism:blood_infused_iron_ingot"))),
                "vampire ammo did not accept the infused iron");
        helper.succeed();
    }

    @GameTest(batch = "blood_addon_interop", template = "empty", templateNamespace = SupernaturalBloodlines.MODID)
    public static void saltProcessingFeedsTheOriginalHolyWaterRecipe(GameTestHelper helper) throws ReflectiveOperationException {
        checkAssembly(helper, HUNTER + "salt_extraction", "minecraft:water_bucket",
                "create_vampirism:salty_bucket", "create_vampirism:salt", 2, 1, 1.0f);
        var pureSalt = recipe(helper, HUNTER + "salt_to_pure_salt");
        helper.assertTrue(pureSalt.getIngredients().stream().anyMatch(i -> i.test(item("create_vampirism:salt")))
                && pureSalt.getIngredients().stream().anyMatch(i -> i.test(item("create_vampirism:holy_pearl"))), "pure salt ingredients changed");
        checkMixingOutputs(helper, pureSalt, "vampirism:pure_salt", "create_vampirism:holy_pearl");
        checkMixing(helper, HUNTER + "pure_salt_to_salty_water", "vampirism:pure_salt",
                "minecraft:water", 300, "vampirism:pure_salt_water");
        var holyWater = recipe(helper, HUNTER + "pure_salt_water_to_holy_water");
        helper.assertTrue(holyWater.getIngredients().stream().anyMatch(i -> i.test(item("vampirism:pure_salt_water")))
                && holyWater.getIngredients().stream().anyMatch(i -> i.test(item("create_vampirism:holy_blessing"))), "holy water ingredients changed");
        checkMixingOutputs(helper, holyWater, "vampirism:holy_water_bottle_normal", "create_vampirism:holy_blessing");
        helper.succeed();
    }

    @GameTest(batch = "blood_addon_interop", template = "empty", templateNamespace = SupernaturalBloodlines.MODID)
    public static void holyWaterCatalystsKeepTheirCauldronProgression(GameTestHelper helper) throws ReflectiveOperationException {
        checkCauldron(helper, "holy_pearl", "minecraft:nautilus_shell", "basic_alchemy");
        checkCauldron(helper, "holy_blessing", "create_vampirism:holy_pearl", "multitask_brewing");
        helper.succeed();
    }

    private static void checkCauldron(GameTestHelper helper, String name, String input, String skill) throws ReflectiveOperationException {
        Recipe<?> recipe = recipe(helper, HUNTER + "alchemical_cauldron/" + name);
        Class<?> type = recipe.getClass();
        helper.assertTrue((int) type.getMethod("getCookingTime").invoke(recipe) == 1200
                && (int) type.getMethod("getRequiredLevel").invoke(recipe) == 1, "wrong cooking time or hunter level for " + name);
        var skills = (java.util.List<?>) type.getMethod("getRequiredSkills").invoke(recipe);
        var expected = VampirismRegistries.SKILL.get().getOptional(ResourceLocation.fromNamespaceAndPath("vampirism", skill)).orElseThrow();
        helper.assertTrue(skills.size() == 1 && skills.getFirst() == expected, "wrong hunter skill for " + name);
        var fluid = (com.mojang.datafixers.util.Either<?, ?>) type.getMethod("getFluid").invoke(recipe);
        helper.assertTrue(((Ingredient) fluid.left().orElseThrow()).test(item("vampirism:holy_water_bottle_normal")), "holy water cannot brew " + name);
        helper.assertTrue(((Ingredient) type.getMethod("getIngredient").invoke(recipe)).test(item(input))
                && ItemStack.matches(recipe.getResultItem(helper.getLevel().registryAccess()), item("create_vampirism:" + name)),
                "wrong cauldron input or output for " + name);
    }

    private static void checkMixingOutputs(GameTestHelper helper, Recipe<?> recipe, String output, String catalyst) throws ReflectiveOperationException {
        var outputs = (java.util.List<?>) recipe.getClass().getMethod("getRollableResultsAsItemStacks").invoke(recipe);
        helper.assertTrue(outputs.size() == 2 && ItemStack.matches((ItemStack) outputs.get(0), item(output))
                && ItemStack.matches((ItemStack) outputs.get(1), item(catalyst)), "mixing must produce " + output + " and return " + catalyst);
    }

    private static Recipe<?> recipe(GameTestHelper helper, String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("create_vampirism", path);
        return helper.getLevel().getRecipeManager().byKey(id).orElseThrow(() -> new IllegalStateException("Missing recipe " + id)).value();
    }

    private static void checkCompacting(GameTestHelper helper, String path, String input, int amount) throws ReflectiveOperationException {
        Recipe<?> recipe = recipe(helper, path);
        helper.assertTrue(recipe.getIngredients().getFirst().test(item(input)), "wrong ingredient for " + path);
        var outputs = (java.util.List<?>) recipe.getClass().getMethod("getFluidResults").invoke(recipe);
        FluidStack output = (FluidStack) outputs.getFirst();
        helper.assertTrue(output.getFluid() == BuiltInRegistries.FLUID.get(ResourceLocation.parse("vampirism:blood"))
                && output.getAmount() == amount, "wrong blood output for " + path);
    }

    private static void checkMixing(GameTestHelper helper, String path, String input, String fluid,
                                    int amount, String output) throws ReflectiveOperationException {
        Recipe<?> recipe = recipe(helper, path);
        helper.assertTrue(recipe.getIngredients().getFirst().test(item(input)), "wrong ingredient for " + path);
        var fluids = (java.util.List<?>) recipe.getClass().getMethod("getFluidIngredients").invoke(recipe);
        var ingredient = (SizedFluidIngredient) fluids.getFirst();
        helper.assertTrue(ingredient.amount() == amount && ingredient.test(new FluidStack(
                BuiltInRegistries.FLUID.get(ResourceLocation.parse(fluid)), amount)), "wrong fluid cost for " + path);
        helper.assertTrue(ItemStack.matches(recipe.getResultItem(helper.getLevel().registryAccess()), item(output)), "wrong output for " + path);
    }

    private static void checkAssembly(GameTestHelper helper, String path, String input, String transitional,
                                      String output, int loops, int steps, float outputChance) throws ReflectiveOperationException {
        Recipe<?> recipe = recipe(helper, path);
        Class<?> type = recipe.getClass();
        helper.assertTrue(((Ingredient) type.getMethod("getIngredient").invoke(recipe)).test(item(input)), "wrong starting ingredient for " + path);
        helper.assertTrue(ItemStack.matches((ItemStack) type.getMethod("getTransitionalItem").invoke(recipe), item(transitional)), "wrong transitional item for " + path);
        helper.assertTrue(ItemStack.matches(recipe.getResultItem(helper.getLevel().registryAccess()), item(output)), "wrong primary output for " + path);
        var sequence = (java.util.List<?>) type.getMethod("getSequence").invoke(recipe);
        helper.assertTrue((int) type.getMethod("getLoops").invoke(recipe) == loops && sequence.size() == steps, "wrong pressing sequence for " + path);
        helper.assertTrue((float) type.getMethod("getOutputChance").invoke(recipe) == outputChance, "wrong output chance for " + path);
        for (Object step : sequence) {
            var pressing = (Recipe<?>) step.getClass().getMethod("getRecipe").invoke(step);
            helper.assertTrue(BuiltInRegistries.RECIPE_SERIALIZER.getKey(pressing.getSerializer()).equals(ResourceLocation.parse("create:pressing"))
                    && pressing.getIngredients().getFirst().test(item(transitional))
                    && ItemStack.matches(pressing.getResultItem(helper.getLevel().registryAccess()), item(transitional)),
                    "wrong pressing step for " + path);
        }
    }
}

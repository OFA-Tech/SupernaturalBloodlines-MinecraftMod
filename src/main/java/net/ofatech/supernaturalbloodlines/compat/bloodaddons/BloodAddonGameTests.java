package net.ofatech.supernaturalbloodlines.compat.bloodaddons;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.shared.tags.OurTags;

@PrefixGameTestTemplate(false)
public final class BloodAddonGameTests {
    private static final String ORGANS = "create_vampirism:vampire/organs_to_blood_line/";

    private BloodAddonGameTests() {
    }

    @GameTest(batch = "blood_addon_interop", template = "empty", templateNamespace = SupernaturalBloodlines.MODID)
    public static void createProcessesHumanoidLiversWithoutChangingTheirFoodTags(GameTestHelper helper) throws ReflectiveOperationException {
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
        helper.assertTrue(!createLiver.is(OurTags.LIVERS) && !animalLiver.is(OurTags.LIVERS), "a Create liver gained hybrid feeding privileges");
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
}

package net.ofatech.supernaturalbloodlines.compat.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.ItemMods;
import net.ofatech.supernaturalbloodlines.core.tint.CoreTint;
import net.ofatech.supernaturalbloodlines.shared.compat.JeiPages;

/**
 * JEI's view of our content (docs/compat/jade-jei.md). JEI finds this class by its annotation, so it is never loaded without JEI. Our recipes are vanilla
 * types or Enchanted's, which JEI already lists; this adds the information pages, takes out of the item list what no creative tab lists, and (with
 * Enchanted) keeps the rites the player has not learned out of Enchanted's rite page.
 */
@JeiPlugin
public class SbJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "jei");
    private static final int RITE_CHECK_TICKS = 40;
    private static boolean tickRegistered;
    private static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (!ModList.get().isLoaded("jei")) {
            return;
        }
        var level = Minecraft.getInstance().level;
        if (level != null && level.getRecipeManager().byKey(UID.withPath("tint_dye")).isPresent()) {
            registration.addRecipes(RecipeTypes.CRAFTING, tintExamples());
        }
        for (JeiPages.Page page : JeiPages.PAGES) {
            List<ItemStack> stacks = new ArrayList<>();
            for (String path : page.items()) {
                boolean modThere = ItemMods.modOf(path).map(m -> ModList.get().isLoaded(m)).orElse(true);
                Optional<Item> item = modThere ? BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path)) : Optional.empty();
                item.ifPresent(i -> stacks.add(new ItemStack(i)));
            }
            if (!stacks.isEmpty()) {
                registration.addIngredientInfo(stacks, VanillaTypes.ITEM_STACK, Component.translatable(page.key()));
            }
        }
    }

    // The special recipe copies components at craft time; JEI needs concrete inputs and outputs.
    private static List<RecipeHolder<CraftingRecipe>> tintExamples() {
        List<RecipeHolder<CraftingRecipe>> examples = new ArrayList<>();
        for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(CoreTint.TINTABLE)) {
            Item item = holder.value();
            var key = BuiltInRegistries.ITEM.getKey(item);
            for (DyeColor dye : DyeColor.values()) {
                var result = new ItemStack(item);
                result.set(CoreTint.TINT.get(), dye);
                var ingredients = NonNullList.of(Ingredient.EMPTY, Ingredient.of(item), Ingredient.of(DyeItem.byColor(dye)));
                var id = UID.withPath("tint_dye/" + key.getNamespace() + "/" + key.getPath() + "/" + dye.getName());
                examples.add(new RecipeHolder<>(id, new ShapelessRecipe("", CraftingBookCategory.MISC, result, ingredients)));
            }
        }
        return examples;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        if (!ModList.get().isLoaded("jei")) {
            return;
        }
        runtime = jeiRuntime;
        hideUnlistedItems(jeiRuntime);
        if (ModList.get().isLoaded("enchanted")) {
            RiteVisibility.reset();
            RiteVisibility.sync(jeiRuntime.getRecipeManager());
            if (!tickRegistered) {
                tickRegistered = true;
                NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
                    if (runtime != null && Minecraft.getInstance().level != null && Minecraft.getInstance().level.getGameTime() % RITE_CHECK_TICKS == 0) {
                        RiteVisibility.sync(runtime.getRecipeManager());
                    }
                });
            }
        }
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    private static void hideUnlistedItems(IJeiRuntime jeiRuntime) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        CreativeModeTabs.tryRebuildTabContents(mc.level.enabledFeatures(), mc.player != null && mc.player.canUseGameMasterBlocks(), mc.level.registryAccess());
        Set<String> listed = new TreeSet<>();
        for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            for (ItemStack stack : tab.getDisplayItems()) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (id.getNamespace().equals(SupernaturalBloodlines.MODID)) {
                    listed.add(id.getPath());
                }
            }
        }
        Set<String> ours = new TreeSet<>();
        BuiltInRegistries.ITEM.keySet().stream().filter(id -> id.getNamespace().equals(SupernaturalBloodlines.MODID)).forEach(id -> ours.add(id.getPath()));
        List<ItemStack> hidden = JeiPages.hiddenItems(ours, listed).stream()
                .map(path -> new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path)))).toList();
        if (!hidden.isEmpty()) {
            jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hidden);
        }
    }
}

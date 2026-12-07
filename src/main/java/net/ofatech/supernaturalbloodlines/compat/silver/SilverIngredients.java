package net.ofatech.supernaturalbloodlines.compat.silver;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Compat wave 3, I21 follow-up: Enchanted's rite and spinning wheel ingredients are exact item ids (no tag form), and the pack's AlmostUnified turns the silver
 * ingot into another mod's. A rite file that names a silver item of one of our silver tags is therefore met by any item of that tag (see {@code SilverIngredientMixin}).
 */
public final class SilverIngredients {
    public static final TagKey<Item> INGOTS = tag("silver_ingots");
    public static final TagKey<Item> NUGGETS = tag("silver_nuggets");

    private SilverIngredients() {
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path));
    }

    /** @return whether {@code have} fills the requirement {@code need}: both are silver ingots, or both silver nuggets, and the requirement asks for no component. */
    public static boolean takes(ItemStack have, ItemStack need) {
        return need.getComponentsPatch().isEmpty() && (need.is(INGOTS) && have.is(INGOTS) || need.is(NUGGETS) && have.is(NUGGETS));
    }
}

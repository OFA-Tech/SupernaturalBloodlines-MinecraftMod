package net.ofatech.supernaturalbloodlines.compat.silver;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Compat wave 3, I21 follow-up: the pack's AlmostUnified turns the silver ingot into another mod's, and Enchanted's rite and spinning wheel ingredients are exact item
 * ids. The two silver tags are the first entries of the {@code rite_item_tags} table (see {@code RiteItemTable}), which lets any item of a tag fill the slot that names
 * the Werewolves silver.
 */
public final class SilverIngredients {
    public static final TagKey<Item> INGOTS = tag("silver_ingots");
    public static final TagKey<Item> NUGGETS = tag("silver_nuggets");

    private SilverIngredients() {
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path));
    }
}

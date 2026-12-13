package net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/** Master and form tags for jewellery: effects read the master tag, slots use the form tags. */
public final class JewelleryTags {
    public static final TagKey<Item> SUNLIGHT = tag("sunlight_ring");
    public static final TagKey<Item> MOONLIGHT = tag("moonlight_ring");
    public static final TagKey<Item> VERVAIN = tag("vervain_ring");
    public static final TagKey<Item> RESURRECTION = tag("resurrection_ring");

    public static final TagKey<Item> RINGS = tag("jewellery/rings");
    public static final TagKey<Item> NECKLACES = tag("jewellery/necklaces");
    public static final TagKey<Item> BRACELETS = tag("jewellery/bracelets");
    public static final TagKey<Item> ALL = tag("jewellery/all");

    /** Every ingot tag that decides a metal: silver_ingots, c:ingots/netherite, c:ingots/gold, c:ingots/iron. */
    public static final TagKey<Item> METALS = tag("jewellery_metals");
    public static final TagKey<Item> BLACK_KYANITE = tag("black_kyanite");

    private JewelleryTags() {
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path));
    }
}
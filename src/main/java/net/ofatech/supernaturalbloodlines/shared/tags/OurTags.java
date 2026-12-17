package net.ofatech.supernaturalbloodlines.shared.tags;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * The shared tags a rule input of ours reads (owner rule 2026-12-07: an input that is not one of our unique items takes its tag, so related items of other mods work).
 * Each is a data file under {@code data/supernaturalbloodlines/tags}; other mods' items sit in them behind {@code "required": false}.
 */
public final class OurTags {
    /** A glass bottle and any other mod's empty bottle: what a bottle of blood is taken into. */
    public static final TagKey<Item> EMPTY_BOTTLES = item("empty_bottles");
    /** A silver blade, Werewolves' silver bolt and anything Werewolves types as silver: what the Silver Poppet guards against. */
    public static final TagKey<Item> SILVER_AMMO = item("silver_ammo");
    /** Our two Ash Daggers (and any other mod's): what desiccates an NPC Original. */
    public static final TagKey<Item> WHITE_OAK_ASH_DAGGERS = item("white_oak_ash_daggers");
    /** Our vervain and any other mod's. */
    public static final TagKey<Item> VERVAIN = item("vervain");
    /** Vampire blood that turns a player who drinks it (TurningHandler) and marks them in the turning (BloodBottles); Vampirism's bottles, and any other mod's. */
    public static final TagKey<Item> VAMPIRE_BLOOD = item("vampire_blood");
    /** Human blood that is drunk (a hybrid in transition, BloodBottles' human blood); Vampirism's blood bottle, and any other mod's. */
    public static final TagKey<Item> BLOOD_DRINKS = item("blood_drinks");
    /** Holy water (the Rite of Purification's slot through rite_item_tags); Vampirism's normal bottle, and any other mod's. */
    public static final TagKey<Item> HOLY_WATER = item("holy_water");
    /** The Werewolves liver and any other mod's: the best raw meat for a hybrid type's blood. */
    public static final TagKey<Item> LIVERS = item("livers");
    /** Enchanted's garlic crop (and any other mod's) in whose last growth stages a vampire is hurt. */
    public static final TagKey<Block> GARLIC_CROPS = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "garlic_crops"));

    /** Vampire-like creatures with a blood pool of ours (Vampirism keeps none for them): an Augustine's diet, triple blood and better saturation. */
    public static final TagKey<net.minecraft.world.entity.EntityType<?>> VAMPIRE_BLOODED = entity("vampire_blooded");
    /** Werewolf creatures with a blood pool of ours; their blood is always laced with vervain (owner 2026-12-10). */
    public static final TagKey<net.minecraft.world.entity.EntityType<?>> WEREWOLF_BLOODED = entity("werewolf_blooded");
    /** Creatures werewolf venom reaches beyond Vampirism's vampire faction (our NPC Originals); hybrids are not in it. */
    public static final TagKey<net.minecraft.world.entity.EntityType<?>> VENOM_VULNERABLE = entity("venom_vulnerable");
    /** Vampirism's hunters: their blood carries what they fight vampires with, more as they rank up (owner 2026-12-10). */
    public static final TagKey<net.minecraft.world.entity.EntityType<?>> HUNTER_BLOODED = entity("hunter_blooded");
    /** NPC Originals: venom only weakens them, as it does an Original player (R42v). */
    public static final TagKey<net.minecraft.world.entity.EntityType<?>> ORIGINALS = entity("originals");

    private OurTags() {
    }

    private static TagKey<net.minecraft.world.entity.EntityType<?>> entity(String path) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path));
    }

    private static TagKey<Item> item(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path));
    }
}

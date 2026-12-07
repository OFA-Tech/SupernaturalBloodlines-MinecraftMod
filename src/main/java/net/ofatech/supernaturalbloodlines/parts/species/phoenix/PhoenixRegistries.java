package net.ofatech.supernaturalbloodlines.parts.species.phoenix;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.SbTabs;

/** What the Phoenix Sword, Eight Lives and the Hunter's Curse register (R820 to R826): four items, two effects, the lives attachment, the magic damage tag. */
public final class PhoenixRegistries {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SupernaturalBloodlines.MODID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, SupernaturalBloodlines.MODID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SupernaturalBloodlines.MODID);

    /** The stone for the sword's hilt: spent in the forging rite. */
    public static final DeferredItem<Item> PHOENIX_STONE = ITEMS.register("phoenix_stone", () -> new Item(new Item.Properties().rarity(Rarity.RARE).fireResistant().stacksTo(16)));
    /** What a stabbed NPC vampire leaves behind: eight of them are the price of Eight Lives. */
    public static final DeferredItem<Item> PHOENIX_SOUL = ITEMS.register("phoenix_soul", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON).fireResistant()));
    public static final DeferredItem<SwordItem> PHOENIX_SWORD = ITEMS.register("phoenix_sword",
            () -> new SwordItem(Tiers.IRON, new Item.Properties().rarity(Rarity.RARE).fireResistant().attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.4F))));
    public static final DeferredItem<HerbPasteItem> HERB_PASTE = ITEMS.register("herb_paste", () -> new HerbPasteItem(new Item.Properties().stacksTo(16)));

    /** The X on a marked creature: infinite, never cleared while the mark is in the world data. */
    public static final DeferredHolder<MobEffect, PhoenixScarEffect> PHOENIX_SCAR = EFFECTS.register("phoenix_scar", PhoenixScarEffect::new);
    /** A soul that was trapped and came back: weak, slow, and hallucinating. */
    public static final DeferredHolder<MobEffect, HauntedEffect> HAUNTED = EFFECTS.register("haunted", HauntedEffect::new);

    /** Lives an Eight Lives holder has left (0 or absent = none). Saved and kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> EIGHT_LIVES = ATTACHMENTS.register("eight_lives",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());

    /** Damage that Eight Lives holders cut by 75%. Other mods and the witch spells add their damage types here. */
    public static final TagKey<DamageType> OFFENSIVE_MAGIC = TagKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "offensive_magic"));

    private PhoenixRegistries() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        EFFECTS.register(modBus);
    }

    /** The creative tab entries; called from the species part's one tab listener ({@code SbTabsTest} counts the listeners). */
    public static void tabs(BuildCreativeModeTabContentsEvent contents) {
        if (contents.getTabKey() == SbTabs.WEAPONS) {
            contents.accept(PHOENIX_SWORD);
        }
        if (contents.getTabKey() == SbTabs.RELICS) {
            contents.accept(PHOENIX_STONE);
            contents.accept(PHOENIX_SOUL);
        }
        if (contents.getTabKey() == SbTabs.BLOOD_AND_CURES) {
            contents.accept(HERB_PASTE);
        }
    }

    /** The attachment alone: core registers it whether the part is on or off, so a world saved with lives keeps them. */
    public static void registerSaved(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    /** Lives left (0 = not a holder), without creating the attachment on someone who has none. */
    public static int lives(net.minecraft.world.entity.Entity e) {
        return e.hasData(EIGHT_LIVES) ? e.getData(EIGHT_LIVES) : 0;
    }
}

package net.ofatech.supernaturalbloodlines.parts.artifacts;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.SbTabs;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.AshDaggerItem;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.BoundRingItem;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.ResurrectionRingItem;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.HearingDeviceItem;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.TheCureItem;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.CompassMode;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.VampireCompassItem;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.VervainBlock;
import net.ofatech.supernaturalbloodlines.parts.artifacts.item.VervainTeaItem;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.JewelleryTags;
import net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.Metal;

/** Everything the artifacts part registers. */
public final class ArtifactItems {
    /** Ten minutes: how long the tea gives the {@code vervain} effect. */
    public static final int VERVAIN_TICKS = 10 * 60 * 20;
    public static final int RING_CHARGES = 3;

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SupernaturalBloodlines.MODID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SupernaturalBloodlines.MODID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, SupernaturalBloodlines.MODID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SupernaturalBloodlines.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, SupernaturalBloodlines.MODID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, SupernaturalBloodlines.MODID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> JEWELLERY_RECIPE =
            RECIPE_SERIALIZERS.register("jewellery", () -> net.ofatech.supernaturalbloodlines.parts.artifacts.jewellery.JewelleryRecipe.SERIALIZER);

    /** The player a ring belongs to. A ring without it is unbound and does nothing. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> BOUND_TO =
            COMPONENTS.registerComponentType("bound_to", b -> b.persistent(UUIDUtil.CODEC).networkSynchronized(UUIDUtil.STREAM_CODEC));

    // built eagerly: the ring's default charges are an Item.Properties value, and the item registry can fill before the component registry
    private static final DataComponentType<Integer> CHARGES_TYPE = DataComponentType.<Integer>builder()
            .persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build();
    /** Uses a Resurrection Ring has left. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGES = COMPONENTS.register("charges", () -> CHARGES_TYPE);

    /** Uses in a jar of mountain ash (R552). */
    public static final int JAR_USES = 16;
    private static final DataComponentType<Integer> ASH_USES_TYPE = DataComponentType.<Integer>builder()
            .persistent(ExtraCodecs.intRange(0, JAR_USES)).networkSynchronized(ByteBufCodecs.VAR_INT).build();
    /** The ash a jar still holds, 0 to {@link #JAR_USES}; a jar with none is a glass bottle again. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ASH_USES = COMPONENTS.register("ash_uses", () -> ASH_USES_TYPE);
    public static DataComponentType<Integer> ashUsesType() {
        return ASH_USES_TYPE;
    }

    /** The metal a jewellery piece was made from: decided by the ingot at craft time. Absent reads as the item's default via {@link #metal(ItemStack)}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Metal>> METAL =
            COMPONENTS.registerComponentType("metal", b -> b.persistent(Metal.CODEC).networkSynchronized(Metal.STREAM_CODEC));

    /** What a Vampire Compass looks for; absent means vampires. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompassMode>> COMPASS_MODE =
            COMPONENTS.registerComponentType("compass_mode", b -> b.persistent(CompassMode.CODEC).networkSynchronized(CompassMode.STREAM_CODEC));

    /**
     * Who a compass is attuned to (R316): sealed, so the client sees only a string it cannot open ({@code LocatorTargets}). Absent: not attuned.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> LOCATOR_SEAL =
            COMPONENTS.registerComponentType("locator_seal", b -> b.persistent(com.mojang.serialization.Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));
    /** The game time an attunement ends. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> LOCATOR_UNTIL =
            COMPONENTS.registerComponentType("locator_until", b -> b.persistent(com.mojang.serialization.Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));
    /** How far the needle says the one looked for is: -1 nothing, 0 very near, else blocks to the nearest hundred (never an exact number). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> LOCATOR_NEAR =
            COMPONENTS.registerComponentType("locator_near", b -> b.persistent(com.mojang.serialization.Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredItem<BoundRingItem> SUN_RING = ITEMS.register("sun_ring", BoundRingItem::new);

    /** Null without Werewolves: the item is not registered then. */
    public static final DeferredItem<BoundRingItem> MOON_RING = ModList.get().isLoaded("werewolves")
            ? ITEMS.register("moon_ring", BoundRingItem::new)
            : null;

    public static final DeferredItem<ResurrectionRingItem> RESURRECTION_RING =
            ITEMS.register("resurrection_ring", () -> new ResurrectionRingItem(CHARGES_TYPE, RING_CHARGES));

    // ---- witch jewellery (Task 1) ----

    public static final DeferredItem<BoundRingItem> VERVAIN_RING = ITEMS.register("vervain_ring", BoundRingItem::new);
    public static final DeferredItem<BoundRingItem> SUN_NECKLACE = ITEMS.register("sun_necklace", BoundRingItem::new);
    public static final DeferredItem<BoundRingItem> VERVAIN_NECKLACE = ITEMS.register("vervain_necklace", BoundRingItem::new);
    public static final DeferredItem<BoundRingItem> SUN_BRACELET = ITEMS.register("sun_bracelet", BoundRingItem::new);
    public static final DeferredItem<BoundRingItem> VERVAIN_BRACELET = ITEMS.register("vervain_bracelet", BoundRingItem::new);

    /** Null without Werewolves: moon pieces exist only when that mod is loaded. */
    public static final DeferredItem<BoundRingItem> MOON_NECKLACE = ModList.get().isLoaded("werewolves")
            ? ITEMS.register("moon_necklace", BoundRingItem::new)
            : null;
    public static final DeferredItem<BoundRingItem> MOON_BRACELET = ModList.get().isLoaded("werewolves")
            ? ITEMS.register("moon_bracelet", BoundRingItem::new)
            : null;

    public static final DeferredItem<Item> BLACK_KYANITE = ITEMS.register("black_kyanite", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> BLACK_RESURRECTION_STONE = ITEMS.register("black_resurrection_stone",
            () -> new Item(new Item.Properties().stacksTo(16)));

    // ---- vervain ----

    public static final DeferredHolder<MobEffect, MobEffect> VERVAIN_EFFECT =
            EFFECTS.register("vervain", () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x5C8A3C) {
            });

    public static final DeferredBlock<VervainBlock> VERVAIN_CROP =
            BLOCKS.register("vervain", () -> new VervainBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
    public static final DeferredItem<ItemNameBlockItem> VERVAIN_SEEDS =
            ITEMS.register("vervain_seeds", () -> new ItemNameBlockItem(VERVAIN_CROP.get(), new Item.Properties()));
    public static final DeferredItem<Item> VERVAIN = ITEMS.register("vervain", () -> new Item(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1f).build())));
    /** R553: vervain sealed away: storage only (a vampire kind who carries it is weakened, never burned); crafted from leather and the herb, opened back to the herb. */
    public static final DeferredItem<Item> VERVAIN_POUCH = ITEMS.register("sealed_vervain_pouch", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<VervainTeaItem> VERVAIN_TEA = ITEMS.register("vervain_tea", () -> new VervainTeaItem(new Item.Properties()
            .stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(0).saturationModifier(0f).alwaysEdible()
                    .effect(() -> new MobEffectInstance(VERVAIN_EFFECT, VERVAIN_TICKS), 1.0f)
                    .usingConvertsTo(Items.GLASS_BOTTLE).build())));

    // ---- ash dagger and the Cure ----

    /** How long the dagger holds an Original: 30 minutes. */
    public static final int DESICCATED_TICKS = 36000;
    private static final ResourceLocation DESICCATED_ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "desiccated");

    /** No movement, no jump; attacking and using items are cancelled in {@link AshDagger}. The grey screen tint is not done. */
    public static final DeferredHolder<MobEffect, MobEffect> DESICCATED =
            EFFECTS.register("desiccated", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x8A8A8A) {
            }.addAttributeModifier(Attributes.MOVEMENT_SPEED, DESICCATED_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.JUMP_STRENGTH, DESICCATED_ID, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /** The dagger stuck in a desiccated player. Saved with the player, not copied on death (it drops instead). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ItemStack>> LODGED_DAGGER =
            ATTACHMENTS.register("lodged_dagger", () -> AttachmentType.builder(() -> ItemStack.EMPTY).serialize(ItemStack.OPTIONAL_CODEC).build());

    public static final DeferredItem<Item> WHITE_OAK_ASH = ITEMS.register("white_oak_ash", () -> new Item(new Item.Properties()));
    public static final DeferredItem<AshDaggerItem> ASH_DAGGER = ITEMS.register("white_oak_ash_dagger", () -> new AshDaggerItem(false));
    /** R205: made only by the Rite of the Cursed Dagger (no recipe, no loot). */
    public static final DeferredItem<AshDaggerItem> CURSED_ASH_DAGGER = ITEMS.register("cursed_white_oak_ash_dagger", () -> new AshDaggerItem(true));
    public static final DeferredItem<TheCureItem> THE_CURE = ITEMS.register("the_cure", TheCureItem::new);

    // ---- compass and hearing device ----

    public static final DeferredItem<VampireCompassItem> VAMPIRE_COMPASS = ITEMS.register("vampire_compass", VampireCompassItem::new);
    public static final DeferredItem<HearingDeviceItem> HEARING_DEVICE = ITEMS.register("hearing_device", HearingDeviceItem::new);

    private ArtifactItems() {
    }

    static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        EFFECTS.register(modBus);
        COMPONENTS.register(modBus);
        ATTACHMENTS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == SbTabs.RELICS) {
                e.accept(SUN_RING);
                if (MOON_RING != null) {
                    e.accept(MOON_RING);
                }
                e.accept(RESURRECTION_RING);
                e.accept(VERVAIN_RING);
                e.accept(SUN_NECKLACE);
                if (MOON_NECKLACE != null) {
                    e.accept(MOON_NECKLACE);
                }
                e.accept(VERVAIN_NECKLACE);
                e.accept(SUN_BRACELET);
                if (MOON_BRACELET != null) {
                    e.accept(MOON_BRACELET);
                }
                e.accept(VERVAIN_BRACELET);
                e.accept(VAMPIRE_COMPASS);
                e.accept(HEARING_DEVICE);
            } else if (e.getTabKey() == SbTabs.WEAPONS) {
                e.accept(ASH_DAGGER);
                e.accept(CURSED_ASH_DAGGER);
            } else if (e.getTabKey() == SbTabs.HERBS_AND_BLOCKS) {
                e.accept(VERVAIN_SEEDS);
                e.accept(VERVAIN);
                e.accept(VERVAIN_POUCH);
                e.accept(WHITE_OAK_ASH);
                e.accept(BLACK_KYANITE);
                e.accept(BLACK_RESURRECTION_STONE);
            } else if (e.getTabKey() == SbTabs.BLOOD_AND_CURES) {
                e.accept(VERVAIN_TEA);
                if (TheCureItem.usable()) {
                    e.accept(THE_CURE);
                }
            }
        });
    }

    /** The metal a jewellery stack has: the component when set to a known metal, else the item's default (netherite for the resurrection ring, silver otherwise). */
    public static Metal metal(ItemStack stack) {
        Metal m = stack.get(METAL.get());
        return m != null && m != Metal.UNKNOWN ? m : Metal.defaultFor(stack.getItem());
    }

    /** Is a copy of {@code item} bound to this player worn (Curios slot or inventory)? Another player's ring does not hide their own. */
    public static boolean isBoundWorn(Player p, Item item) {
        return findBoundWorn(p, item, s -> true).isPresent();
    }

    /** The one rule every ring goes by: only a copy bound to its wearer works; an unbound ring or another player's does nothing. */
    public static java.util.Optional<ItemStack> findBoundWorn(Player p, Item item, java.util.function.Predicate<ItemStack> filter) {
        return ArtifactSlots.findWorn(p, item, s -> isBoundTo(s, p.getUUID()) && filter.test(s));
    }

    /** Tag form of {@link #isBoundWorn}: any piece of the tag bound to the player counts. */
    public static boolean isBoundWorn(Player p, net.minecraft.tags.TagKey<Item> tag) {
        return findBoundWorn(p, tag, s -> true).isPresent();
    }

    /** Tag form of {@link #findBoundWorn}: the first worn stack of the tag that is bound to the player and passes the filter. */
    public static java.util.Optional<ItemStack> findBoundWorn(Player p, net.minecraft.tags.TagKey<Item> tag, java.util.function.Predicate<ItemStack> filter) {
        return ArtifactSlots.findWorn(p, tag, s -> isBoundTo(s, p.getUUID()) && filter.test(s));
    }

    public static boolean isBoundTo(ItemStack stack, UUID id) {
        return id.equals(stack.get(BOUND_TO.get()));
    }
}

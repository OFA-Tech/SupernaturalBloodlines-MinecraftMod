package net.ofatech.supernaturalbloodlines.parts.artifacts;

import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.SbTabs;
import net.ofatech.supernaturalbloodlines.parts.artifacts.block.MountainAshLineBlock;
import net.ofatech.supernaturalbloodlines.parts.artifacts.block.MountainAshLineBlockEntity;

/**
 * Mountain ash (R95): a tree (sapling, log, leaves, planks; a rare tree in forests through the biome modifier
 * {@code mountain_ash_trees}), {@code mountain_ash_dust} cut from its logs, and the line the dust lays: it stops
 * vampires and werewolves (see {@link MountainAshLineBlock}).
 */
public final class MountainAsh {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SupernaturalBloodlines.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SupernaturalBloodlines.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SupernaturalBloodlines.MODID);

    public static final ResourceKey<ConfiguredFeature<?, ?>> TREE = ResourceKey.create(Registries.CONFIGURED_FEATURE,
            ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "mountain_ash"));
    /** Mobs the emissary-strengthened line also stops (data: {@code tags/entity_type/supernatural_mobs.json}, plan 9 fills it). */
    public static final TagKey<EntityType<?>> SUPERNATURAL_MOBS = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "supernatural_mobs"));

    private static final TreeGrower GROWER = new TreeGrower(SupernaturalBloodlines.MODID + ":mountain_ash",
            Optional.empty(), Optional.of(TREE), Optional.empty());

    public static final DeferredBlock<RotatedPillarBlock> LOG = BLOCKS.register("mountain_ash_log",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG)));
    public static final DeferredBlock<Block> PLANKS = BLOCKS.register("mountain_ash_planks",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)));
    public static final DeferredBlock<LeavesBlock> LEAVES = BLOCKS.register("mountain_ash_leaves",
            () -> new LeavesBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)));
    public static final DeferredBlock<SaplingBlock> SAPLING = BLOCKS.register("mountain_ash_sapling",
            () -> new SaplingBlock(GROWER, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)));
    /** Hardness is small but not 0: a 0 would make the destroy progress a division by zero, and "speed 0" must mean "never". */
    public static final DeferredBlock<MountainAshLineBlock> LINE = BLOCKS.register("mountain_ash_line",
            () -> new MountainAshLineBlock(BlockBehaviour.Properties.of().noOcclusion().pushReaction(PushReaction.DESTROY)
                    .strength(0.05f).sound(SoundType.SAND)));

    public static final DeferredItem<BlockItem> LOG_ITEM = ITEMS.registerSimpleBlockItem(LOG);
    public static final DeferredItem<BlockItem> PLANKS_ITEM = ITEMS.registerSimpleBlockItem(PLANKS);
    public static final DeferredItem<BlockItem> LEAVES_ITEM = ITEMS.registerSimpleBlockItem(LEAVES);
    public static final DeferredItem<BlockItem> SAPLING_ITEM = ITEMS.registerSimpleBlockItem(SAPLING);
    /** Placed like redstone dust: a click on the top of a solid block lays a line. */
    public static final DeferredItem<ItemNameBlockItem> DUST = ITEMS.register("mountain_ash_dust",
            () -> new ItemNameBlockItem(LINE.get(), new Item.Properties()));

    /** R552: 16 uses of ash in a glass bottle, safe for anyone to carry. */
    public static final DeferredItem<net.ofatech.supernaturalbloodlines.parts.artifacts.item.MountainAshJarItem> JAR = ITEMS.register("mountain_ash_jar",
            net.ofatech.supernaturalbloodlines.parts.artifacts.item.MountainAshJarItem::new);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MountainAshLineBlockEntity>> LINE_ENTITY =
            BLOCK_ENTITIES.register("mountain_ash_line", () -> BlockEntityType.Builder.of(MountainAshLineBlockEntity::new, LINE.get()).build(null));

    private MountainAsh() {
    }

    /** For tests: runs Ashwarden for one entity now (the listener only does it every 5 ticks, and fake players do not tick). */
    @org.jetbrains.annotations.VisibleForTesting
    public static void ashwardenNow(net.minecraft.world.entity.LivingEntity entity) {
        entity.tickCount -= entity.tickCount % MountainAshRules.ASHWARDEN_CHECK_TICKS;
        MountainAshRules.ashwarden(entity);
    }

    /** The push of Ashwarden for the ward (R303): {@code away} is a flat unit vector. */
    public static void pushBack(net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.phys.Vec3 away) {
        MountainAshRules.pushBack(entity, away);
    }

    /** For tests: lets a player the player list does not have (a fake player) own lines; unpin with {@link #unpinOwner}. */
    @org.jetbrains.annotations.VisibleForTesting
    public static void pinOwner(net.minecraft.world.entity.player.Player player) {
        MountainAshRules.pinOwner(player.getUUID(), player);
    }

    @org.jetbrains.annotations.VisibleForTesting
    public static void unpinOwner(net.minecraft.world.entity.player.Player player) {
        MountainAshRules.pinOwner(player.getUUID(), null);
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == SbTabs.HERBS_AND_BLOCKS) {
                e.accept(LOG_ITEM);
                e.accept(PLANKS_ITEM);
                e.accept(LEAVES_ITEM);
                e.accept(SAPLING_ITEM);
                e.accept(DUST);
                e.accept(JAR);
            }
        });
        MountainAshRules.register();
        AshBarrier.register(modBus);
        net.ofatech.supernaturalbloodlines.shared.rite.ForcedRiteProbe.setRing(e -> AshBarrier.insideRing(e.level(), e.blockPosition()));
        // last, and not for a cancelled placement: a line that was really laid by a player counts for the Witch ladder
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent e) -> {
            if (!e.isCanceled() && e.getEntity() instanceof net.minecraft.world.entity.player.Player p && e.getPlacedBlock().is(LINE.get())) {
                net.ofatech.supernaturalbloodlines.shared.supernatural.TaskSignals.fire(p, "mountain_ash_placed", 1);
            }
        });
    }
}

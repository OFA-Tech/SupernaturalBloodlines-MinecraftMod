package net.ofatech.supernaturalbloodlines.compat.burnt;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.pixelbank.burnt.procedures.BurnBabyProcedure;

/**
 * What Burnt's fire does to our blocks, with Burnt's own burn call ({@code BurnBabyProcedure}, the one its fire runs on each block it takes) and its real
 * block tags. Links Burnt, so {@link net.ofatech.supernaturalbloodlines.compat.CompatGameTests} registers this class only when it is loaded. A block of a part
 * or mod that is off is not registered and its test passes without running.
 */
@PrefixGameTestTemplate(false)
public final class BurntGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final TagKey<Block> WILL_NOT_BURN = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("burnt", "will_not_burn"));
    private static final TagKey<Block> FIRE_RESISTANT = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("burnt", "fire_resistant"));

    private BurntGameTests() {
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElse(null);
    }

    private static String idOf(BlockState s) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();
    }

    /** Burnt's fire taking the block at {@code pos}. */
    private static void burn(GameTestHelper helper, BlockPos pos) {
        BlockPos at = helper.absolutePos(pos);
        BurnBabyProcedure.execute(helper.getLevel(), at.getX(), at.getY(), at.getZ());
    }

    private static long dropped(GameTestHelper helper, String item) {
        ServerLevel level = helper.getLevel();
        AABB area = new AABB(helper.absolutePos(new BlockPos(2, 1, 2))).inflate(4);
        return level.getEntitiesOfClass(ItemEntity.class, area).stream()
                .filter(e -> BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).toString().equals(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWhiteOakLogBurntByBurntLeavesWhiteOakAshWhenTheBurnIsOver(GameTestHelper helper) {
        Block log = block(NS + ":white_oak_log");
        // the log is the species part's, the ash item the artifacts part's: with either off there is nothing to drop
        if (log == null || !BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(NS + ":white_oak_ash"))) {
            helper.succeed();
            return;
        }
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, log.defaultBlockState());
        burn(helper, pos);
        String now = idOf(helper.getBlockState(pos));
        helper.assertTrue(now.startsWith("burnt:"), "setup: Burnt's fire did not take the log (it is " + now + ")");
        BurntAsh.poll(helper.getLevel());
        helper.assertTrue(dropped(helper, NS + ":white_oak_ash") == 0, "the ash came while the log was still burning");
        // the burn ends: Burnt's last stage of a log
        Block burnt = block("burnt:burnt_log");
        helper.assertTrue(burnt != null, "setup: no burnt:burnt_log in Burnt");
        helper.setBlock(pos, burnt.defaultBlockState());
        BurntAsh.poll(helper.getLevel());
        helper.assertTrue(dropped(helper, NS + ":white_oak_ash") == 1, "no ash, or too much, where the log burned: " + dropped(helper, NS + ":white_oak_ash"));
        BurntAsh.poll(helper.getLevel());
        helper.assertTrue(dropped(helper, NS + ":white_oak_ash") == 1, "the ash came twice");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLogMinedOrReplacedByAnotherBlockLeavesNoAsh(GameTestHelper helper) {
        Block log = block(NS + ":white_oak_log");
        if (log == null) {
            helper.succeed();
            return;
        }
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, log.defaultBlockState());
        helper.setBlock(pos, Blocks.AIR.defaultBlockState());
        helper.setBlock(pos, log.defaultBlockState());
        helper.setBlock(pos, Blocks.DIRT.defaultBlockState());
        helper.assertTrue(BurntAshLedger.get(helper.getLevel()).entries().get(helper.absolutePos(pos).asLong()) == null, "a log that was not burnt is waiting for ash");
        BurntAsh.poll(helper.getLevel());
        helper.assertTrue(dropped(helper, NS + ":white_oak_ash") == 0, "ash from a log nobody burnt");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRipeWolfsbaneCropBurntAwayLeavesItsAsh(GameTestHelper helper) {
        Block crop = block(NS + ":yellow_wolfsbane");
        if (!(crop instanceof CropBlock wolfsbane)) {
            helper.succeed();
            return;
        }
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState());
        helper.setBlock(pos, wolfsbane.getStateForAge(wolfsbane.getMaxAge()));
        burn(helper, pos);
        String now = idOf(helper.getBlockState(pos));
        helper.assertTrue(now.startsWith("burnt:"), "setup: Burnt's fire did not take the crop (it is " + now + ")");
        helper.setBlock(pos, Blocks.AIR.defaultBlockState());
        BurntAsh.poll(helper.getLevel());
        helper.assertTrue(dropped(helper, NS + ":yellow_wolfsbane_ash") == 1, "no wolfsbane ash where the crop burned: " + dropped(helper, NS + ":yellow_wolfsbane_ash"));
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void ourRitualBlocksAreInBurntsNoBurnTags(GameTestHelper helper) {
        helper.assertTrue(!Blocks.OAK_PLANKS.defaultBlockState().is(WILL_NOT_BURN), "control: oak planks must not be in burnt:will_not_burn");
        for (String id : List.of(NS + ":mountain_ash_line", NS + ":cocoon", NS + ":blood_stone", NS + ":condensed_magicule", "enchanted:ritual_chalk", "enchanted:nether_chalk",
                "enchanted:otherwhere_chalk", "enchanted:golden_chalk", "enchanted:altar")) {
            Block b = block(id);
            if (b != null) {
                helper.assertTrue(b.defaultBlockState().is(WILL_NOT_BURN), id + " is not in burnt:will_not_burn");
                helper.assertTrue(b.defaultBlockState().is(FIRE_RESISTANT), id + " is not in burnt:fire_resistant");
            }
        }
        // with Burnt alone none of them is registered: the tags name blocks that are not there, and the set only has to boot
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRitualBlockSurvivesBurntsOwnBurnCall(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, Blocks.OAK_PLANKS.defaultBlockState());
        burn(helper, pos);
        helper.assertTrue(idOf(helper.getBlockState(pos)).startsWith("burnt:"), "control: Burnt's burn call did not take oak planks (it is " + idOf(helper.getBlockState(pos)) + ")");
        for (String id : List.of(NS + ":mountain_ash_line", NS + ":cocoon", NS + ":blood_stone", NS + ":condensed_magicule", "enchanted:ritual_chalk", "enchanted:altar")) {
            Block b = block(id);
            if (b == null) {
                continue;
            }
            BlockState before = b.defaultBlockState();
            helper.setBlock(pos, before);
            burn(helper, pos);
            helper.assertTrue(helper.getBlockState(pos).is(b), id + " was burnt away: it is " + idOf(helper.getBlockState(pos)));
        }
        helper.succeed();
    }
}

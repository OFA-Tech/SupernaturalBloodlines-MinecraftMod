package net.ofatech.supernaturalbloodlines.compat.burnt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;

/**
 * Owner 2026-12-19: Tensura's black fire spreads like Burnt's soul fire, as black fire, through its own block tick; it follows doFireTick, Burnt's soul burn
 * settings and Burnt's claim protection. Registered only with Tensura and Burnt Additions (the part of Burnt that has soul fire).
 */
@PrefixGameTestTemplate(false)
public final class BlackFireSpreadGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private BlackFireSpreadGameTests() {
    }

    private static Block blackFire() {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("tensura:black_fire"));
    }

    /** A 5x5 grass floor at y=1 with young black fire in the middle; returns the fire's relative position. */
    private static BlockPos field(GameTestHelper helper, Block floor) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 1, z), floor);
                helper.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            }
        }
        BlockPos fire = new BlockPos(2, 2, 2);
        helper.setBlock(fire, blackFire().defaultBlockState());
        return fire;
    }

    /** Runs the fire's own block tick (the path the scheduler takes) a few times; the soul spread chance at 100% is 0.99 a try. */
    private static void tick(GameTestHelper helper, BlockPos rel, int times) {
        BlockPos abs = helper.absolutePos(rel);
        for (int i = 0; i < times; i++) {
            BlockState state = helper.getLevel().getBlockState(abs);
            if (!state.is(blackFire())) {
                return;
            }
            if (state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_15) > 1) {
                return; // it spread already
            }
            state.tick(helper.getLevel(), abs, helper.getLevel().random);
        }
    }

    private static int spread(GameTestHelper helper) {
        int n = 0;
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                if ((x != 2 || z != 2) && helper.getBlockState(new BlockPos(x, 2, z)).is(blackFire())) {
                    n++;
                }
            }
        }
        return n;
    }

    private static void withRules(GameTestHelper helper, boolean fireTick, boolean on, boolean spreading, Runnable body) {
        GameRules.BooleanValue rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_DOFIRETICK);
        boolean oldTick = rule.get();
        Object[] old = BlackFireSpread.SoulConfig.snapshot();
        try {
            rule.set(fireTick, helper.getLevel().getServer());
            BlackFireSpread.SoulConfig.set(on, spreading, 100.0);
            BlackFireSpread.testPlayerNear = true;
            body.run();
        } finally {
            BlackFireSpread.testPlayerNear = false;
            rule.set(oldTick, helper.getLevel().getServer());
            BlackFireSpread.SoulConfig.restore(old);
        }
    }

    /** Like soul fire, black fire spreads only with a player near (the test server has no real player). */
    @GameTest(template = "tall", templateNamespace = NS)
    public static void blackFireDoesNotSpreadWithNoPlayerNear(GameTestHelper helper) {
        BlockPos fire = field(helper, Blocks.GRASS_BLOCK);
        GameRules.BooleanValue rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_DOFIRETICK);
        boolean oldTick = rule.get();
        Object[] old = BlackFireSpread.SoulConfig.snapshot();
        try {
            rule.set(true, helper.getLevel().getServer());
            BlackFireSpread.SoulConfig.set(true, true, 100.0);
            tick(helper, fire, 6);
        } finally {
            rule.set(oldTick, helper.getLevel().getServer());
            BlackFireSpread.SoulConfig.restore(old);
        }
        helper.assertTrue(spread(helper) == 0, "black fire spread with no player near");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void blackFireSpreadsAsBlackFireOverGrassLikeSoulFire(GameTestHelper helper) {
        BlockPos fire = field(helper, Blocks.GRASS_BLOCK);
        withRules(helper, true, true, true, () -> tick(helper, fire, 6));
        helper.assertTrue(spread(helper) >= 4, "black fire did not spread over grass: " + spread(helper) + " new fires");
        helper.assertTrue(helper.getBlockState(fire).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_15) >= 2,
                "the fire did not mark that it spread");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void blackFireSpreadsOverPlanksButNotStone(GameTestHelper helper) {
        BlockPos fire = field(helper, Blocks.OAK_PLANKS);
        withRules(helper, true, true, true, () -> tick(helper, fire, 6));
        helper.assertTrue(spread(helper) >= 4, "black fire did not spread over planks");
        BlockPos fire2 = field(helper, Blocks.STONE);
        withRules(helper, true, true, true, () -> tick(helper, fire2, 6));
        helper.assertTrue(spread(helper) == 0, "black fire spread over stone");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void doFireTickAndBurntsSoulSettingsStopTheSpread(GameTestHelper helper) {
        boolean[][] cases = {{false, true, true}, {true, false, true}, {true, true, false}};
        for (boolean[] c : cases) {
            BlockPos fire = field(helper, Blocks.GRASS_BLOCK);
            withRules(helper, c[0], c[1], c[2], () -> tick(helper, fire, 6));
            helper.assertTrue(spread(helper) == 0, "black fire spread with doFireTick " + c[0] + ", soulBurnOn " + c[1] + ", soulBurnSpreading " + c[2]);
        }
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void burntsClaimProtectionStopsTheSpread(GameTestHelper helper) {
        BlockPos fire = field(helper, Blocks.GRASS_BLOCK);
        BlackFireSpread.TestBlocker.register();
        BlackFireSpread.TestBlocker.on = true;
        try {
            withRules(helper, true, true, true, () -> tick(helper, fire, 6));
        } finally {
            BlackFireSpread.TestBlocker.on = false;
        }
        helper.assertTrue(spread(helper) == 0, "black fire spread into protected land");
        helper.succeed();
    }

    /**
     * Owner 2026-12-19, black lightning on an acacia tree: the black fire sat on the leaves and nothing burned. A small acacia tree with black fire put on
     * its crown the way Tensura's lightning bolt puts it (FireBlock.canBePlacedAt, then setBlockAndUpdate), left to the real block scheduler: the crown
     * must start burning through Burnt's own burn (a burnt or burnt_additions block), and the fire stays black.
     */
    @GameTest(template = "tall", templateNamespace = NS, timeoutTicks = 600)
    public static void blackFireOnATreeBurnsItTheBurntWay(GameTestHelper helper) {
        helper.getLevel().getGameRules().getRule(GameRules.RULE_DOFIRETICK).set(true, helper.getLevel().getServer());
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
                for (int y = 1; y <= 7; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
                helper.setBlock(new BlockPos(x, 4, z), Blocks.ACACIA_LEAVES);
                helper.setBlock(new BlockPos(x, 5, z), Blocks.ACACIA_LEAVES);
            }
        }
        for (int y = 1; y <= 4; y++) {
            helper.setBlock(new BlockPos(1, y, 1), Blocks.ACACIA_LOG);
        }
        int fires = 0;
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                BlockPos abs = helper.absolutePos(new BlockPos(x, 6, z));
                if (net.minecraft.world.level.block.BaseFireBlock.canBePlacedAt(helper.getLevel(), abs, net.minecraft.core.Direction.UP)) {
                    helper.getLevel().setBlockAndUpdate(abs, blackFire().defaultBlockState());
                    fires++;
                }
            }
        }
        helper.assertTrue(fires > 0, "no black fire could be put on the crown");
        helper.succeedWhen(() -> {
            String burning = null;
            for (BlockPos p : BlockPos.betweenClosed(0, 1, 0, 2, 6, 2)) {
                String ns = BuiltInRegistries.BLOCK.getKey(helper.getBlockState(p).getBlock()).getNamespace();
                if (ns.equals("burnt") || ns.equals("burnt_additions")) {
                    burning = ns;
                }
            }
            helper.assertTrue(burning != null, "the tree under the black fire is not burning the Burnt way");
        });
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void spreadBlackFireKeepsTensurasDamageAndEffect(GameTestHelper helper) {
        BlockPos fire = field(helper, Blocks.GRASS_BLOCK);
        withRules(helper, true, true, true, () -> tick(helper, fire, 6));
        BlockPos child = null;
        for (BlockPos p : new BlockPos[] {fire.east(), fire.west(), fire.north(), fire.south()}) {
            if (helper.getBlockState(p).is(blackFire())) {
                child = p;
            }
        }
        helper.assertTrue(child != null, "no black fire spread next to the source");
        var victim = TestPlayers.createVulnerable(helper);
        BlockPos abs = helper.absolutePos(child);
        victim.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5);
        float before = victim.getHealth();
        helper.getBlockState(child).entityInside(helper.getLevel(), abs, victim);
        helper.assertTrue(victim.getHealth() < before, "the spread fire did not hurt");
        helper.assertTrue(victim.hasEffect(io.github.manasmods.tensura.registry.effect.TensuraMobEffects.getReference(
                io.github.manasmods.tensura.registry.effect.TensuraMobEffects.BLACK_BURN)), "the spread fire gave no Black Burn");
        helper.succeed();
    }
}

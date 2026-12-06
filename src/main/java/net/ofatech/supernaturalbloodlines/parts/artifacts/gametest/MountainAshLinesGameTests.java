package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.MountainAsh;
import net.ofatech.supernaturalbloodlines.parts.artifacts.block.MountainAshLineBlock;

/**
 * How mountain ash lies in the world: lines join like redstone dust (level, up a wall, down a step), dust coats the face of a
 * wall or ceiling, and a cell with ash on a wall face stops prey like a floor line does, so a shape closed with wall pieces holds.
 */
@PrefixGameTestTemplate(false)
public final class MountainAshLinesGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private MountainAshLinesGameTests() {
    }

    /** The test floor with nothing on it. */
    private static void clear(GameTestHelper helper) {
        MountainAshGameTests.lay(helper);
        helper.setBlock(MountainAshGameTests.LINE, Blocks.AIR);
    }

    /** Uses a piece of dust on {@code face} of the block at {@code support}, as a player does. */
    private static InteractionResult dust(GameTestHelper helper, ServerPlayer player, BlockPos support, Direction face) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MountainAsh.DUST.get(), 16));
        BlockPos abs = helper.absolutePos(support);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).relative(face, 0.5), face, abs, false);
        return player.getMainHandItem().useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, player.getMainHandItem(), hit));
    }

    private static RedstoneSide side(BlockState line, Direction d) {
        return line.getValue(MountainAshLineBlock.connection(d));
    }

    private static void assertLine(GameTestHelper helper, BlockPos at, String what) {
        helper.assertTrue(helper.getBlockState(at).is(MountainAsh.LINE.get()), what + ": " + helper.getBlockState(at));
    }

    // ---- joining ----

    @GameTest(template = "tall", templateNamespace = NS)
    public static void adjacentLinesJoinUpAndAloneIsADot(GameTestHelper helper) {
        clear(helper);
        ServerPlayer p = MountainAshGameTests.player(helper);
        BlockPos a = new BlockPos(5, 1, 1);
        BlockPos b = new BlockPos(6, 1, 1);
        helper.assertTrue(dust(helper, p, a.below(), Direction.UP).consumesAction(), "setup: no line at a");
        BlockState alone = helper.getBlockState(a);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            helper.assertTrue(side(alone, d) == RedstoneSide.NONE, "a lone line joins " + d + ": " + alone);
        }
        helper.assertTrue(dust(helper, p, b.below(), Direction.UP).consumesAction(), "setup: no line at b");
        BlockState left = helper.getBlockState(a);
        BlockState right = helper.getBlockState(b);
        helper.assertTrue(side(left, Direction.EAST) == RedstoneSide.SIDE, "the first line does not join the second: " + left);
        helper.assertTrue(side(right, Direction.WEST) == RedstoneSide.SIDE, "the second line does not join the first: " + right);
        helper.assertTrue(side(left, Direction.NORTH) == RedstoneSide.NONE && side(left, Direction.SOUTH) == RedstoneSide.NONE, "a line joins sideways: " + left);

        helper.setBlock(b, Blocks.AIR);
        BlockState back = helper.getBlockState(a);
        helper.assertTrue(side(back, Direction.EAST) == RedstoneSide.NONE && side(back, Direction.WEST) == RedstoneSide.NONE,
                "the first line still joins a line that is gone: " + back);
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aLineClimbsAWallAndStepsDown(GameTestHelper helper) {
        clear(helper);
        ServerPlayer p = MountainAshGameTests.player(helper);
        BlockPos floorLine = new BlockPos(5, 1, 1);
        BlockPos step = new BlockPos(6, 1, 1);
        BlockPos topLine = step.above();
        helper.setBlock(step, Blocks.STONE);
        dust(helper, p, floorLine.below(), Direction.UP);
        helper.assertTrue(side(helper.getBlockState(floorLine), Direction.EAST) == RedstoneSide.NONE, "joins a wall with nothing on it");
        helper.assertTrue(dust(helper, p, step, Direction.UP).consumesAction(), "setup: no line on top of the step");
        assertLine(helper, topLine, "the line on top of the step");

        helper.assertTrue(side(helper.getBlockState(floorLine), Direction.EAST) == RedstoneSide.UP,
                "the floor line does not climb the step: " + helper.getBlockState(floorLine));
        helper.assertTrue(side(helper.getBlockState(topLine), Direction.WEST) == RedstoneSide.SIDE,
                "the line on top does not go down to the floor line: " + helper.getBlockState(topLine));

        helper.setBlock(topLine, Blocks.AIR);
        helper.assertTrue(side(helper.getBlockState(floorLine), Direction.EAST) == RedstoneSide.NONE,
                "the floor line still climbs: " + helper.getBlockState(floorLine));
        helper.succeed();
    }

    /** A line saved before the connections existed has none; the tick its block entity asks for at load gives it its neighbours. */
    @GameTest(template = "tall", templateNamespace = NS)
    public static void anOldLineJoinsUpWhenItTicks(GameTestHelper helper) {
        clear(helper);
        helper.setBlock(new BlockPos(5, 1, 1), MountainAsh.LINE.get());
        helper.setBlock(new BlockPos(6, 1, 1), MountainAsh.LINE.get());
        BlockPos abs = helper.absolutePos(new BlockPos(6, 1, 1));
        helper.getBlockState(new BlockPos(6, 1, 1)).tick(helper.getLevel(), abs, helper.getLevel().random);
        helper.assertTrue(side(helper.getBlockState(new BlockPos(6, 1, 1)), Direction.WEST) == RedstoneSide.SIDE,
                "the old line did not join: " + helper.getBlockState(new BlockPos(6, 1, 1)));
        helper.assertTrue(MountainAsh.LINE.get().defaultBlockState().getValue(MountainAshLineBlock.FLOOR), "a line with no saved properties is not a floor line");
        helper.succeed();
    }

    // ---- walls and ceilings ----

    @GameTest(template = "tall", templateNamespace = NS)
    public static void dustCoatsAWallAndACeilingAndJoinsTheFloorLine(GameTestHelper helper) {
        clear(helper);
        ServerPlayer p = MountainAshGameTests.player(helper);
        BlockPos cell = new BlockPos(7, 1, 1);
        BlockPos wall = cell.east();
        helper.setBlock(wall, Blocks.STONE);

        helper.assertTrue(dust(helper, p, wall, Direction.WEST).consumesAction(), "the dust was not placed on the wall");
        BlockState coated = helper.getBlockState(cell);
        helper.assertTrue(coated.is(MountainAsh.LINE.get()) && MountainAshLineBlock.hasFace(coated, Direction.EAST), "no ash on the east wall: " + coated);
        helper.assertTrue(!MountainAshLineBlock.hasFace(coated, Direction.DOWN), "a wall coat has a floor: " + coated);

        BlockPos ceilingCell = new BlockPos(3, 2, 1);
        helper.setBlock(ceilingCell.above(), Blocks.STONE);
        helper.assertTrue(dust(helper, p, ceilingCell.above(), Direction.DOWN).consumesAction(), "the dust was not placed on the ceiling");
        helper.assertTrue(MountainAshLineBlock.hasFace(helper.getBlockState(ceilingCell), Direction.UP), "no ash on the ceiling: " + helper.getBlockState(ceilingCell));

        // the floor under the coat joins it: one cell, two faces, the line climbs the wall
        helper.assertTrue(dust(helper, p, cell.below(), Direction.UP).consumesAction(), "the dust was not placed on the floor of the coated cell");
        BlockState both = helper.getBlockState(cell);
        helper.assertTrue(MountainAshLineBlock.hasFace(both, Direction.DOWN) && MountainAshLineBlock.hasFace(both, Direction.EAST), "the cell lost a face: " + both);
        helper.assertTrue(side(both, Direction.EAST) == RedstoneSide.UP, "the floor line does not climb the coat: " + both);
        long dust = Block.getDrops(both, helper.getLevel(), helper.absolutePos(cell), null).stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(dust == 2, "two faces drop " + dust + " dust");

        // a face loses its block: only that face goes; the last one takes the line with it
        helper.setBlock(wall, Blocks.AIR);
        BlockState floorOnly = helper.getBlockState(cell);
        helper.assertTrue(MountainAshLineBlock.hasFace(floorOnly, Direction.DOWN) && !MountainAshLineBlock.hasFace(floorOnly, Direction.EAST),
                "the coat stayed with no wall: " + floorOnly);
        helper.setBlock(cell.below(), Blocks.AIR);
        helper.assertTrue(helper.getBlockState(cell).isAir(), "a line with no face left stayed: " + helper.getBlockState(cell));
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aWallCoatStopsPreyAndNobodyElse(GameTestHelper helper) {
        clear(helper);
        ServerPlayer p = MountainAshGameTests.player(helper);
        BlockPos pillar = new BlockPos(7, 1, 0);
        helper.setBlock(pillar, Blocks.STONE);
        helper.assertTrue(dust(helper, p, pillar, Direction.SOUTH).consumesAction(), "setup: the dust was not placed on the wall");
        helper.assertTrue(helper.getBlockState(new BlockPos(7, 1, 1)).is(MountainAsh.LINE.get()), "setup: no coat in the cell");

        MountainAshGameTests.assertStopped(helper, MountainAshGameTests.spawn(helper, "vampirism:vampire", new BlockPos(4, 1, 1)), "a vampire mob");
        MountainAshGameTests.assertStopped(helper, MountainAshGameTests.vampirePlayer(helper), "a vampire player");
        MountainAshGameTests.assertPasses(helper, MountainAshGameTests.player(helper), "a human player");
        MountainAshGameTests.assertPasses(helper, helper.spawn(EntityType.ZOMBIE, new BlockPos(4, 1, 1)), "a zombie");
        helper.succeed();
    }

    /**
     * A ring of eight cells around (8, 1, 8): six floor lines, and on the east and north sides coats on the face of a pillar. From
     * the middle a vampire reaches no further than the ring in any direction, and with one wall piece gone it walks out there.
     */
    @GameTest(template = "tall", templateNamespace = NS)
    public static void aShapeClosedWithWallPiecesHoldsAVampire(GameTestHelper helper) {
        for (int x = 5; x <= 11; x++) {
            for (int z = 5; z <= 11; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
                helper.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
            }
        }
        ServerPlayer p = MountainAshGameTests.player(helper);
        helper.setBlock(new BlockPos(10, 1, 8), Blocks.STONE);
        helper.setBlock(new BlockPos(8, 1, 6), Blocks.STONE);
        for (int x = 7; x <= 9; x++) {
            for (int z = 7; z <= 9; z++) {
                if (x == 8 && z == 8) {
                    continue;
                }
                if (x == 9 && z == 8) {
                    helper.assertTrue(dust(helper, p, new BlockPos(10, 1, 8), Direction.WEST).consumesAction(), "setup: no coat on the east pillar");
                } else if (x == 8 && z == 7) {
                    helper.assertTrue(dust(helper, p, new BlockPos(8, 1, 6), Direction.SOUTH).consumesAction(), "setup: no coat on the north pillar");
                } else {
                    helper.assertTrue(dust(helper, p, new BlockPos(x, 0, z), Direction.UP).consumesAction(), "setup: no line at " + x + "," + z);
                }
                assertLine(helper, new BlockPos(x, 1, z), "the ring at " + x + "," + z);
            }
        }
        helper.assertTrue(!MountainAshLineBlock.hasFace(helper.getBlockState(new BlockPos(9, 1, 8)), Direction.DOWN), "setup: the east piece is a floor line");

        Entity vampire = MountainAshGameTests.vampirePlayer(helper);
        Vec3 east = leave(helper, vampire, 1, 0);
        Vec3 west = leave(helper, vampire, -1, 0);
        Vec3 south = leave(helper, vampire, 0, 1);
        Vec3 north = leave(helper, vampire, 0, -1);
        helper.assertTrue(east.x < 9.0 && west.x > 8.0 && south.z < 9.0 && north.z > 8.0,
                "the vampire left the ring: east " + east + " west " + west + " south " + south + " north " + north);

        Vec3 human = leave(helper, MountainAshGameTests.player(helper), -1, 0);
        helper.assertTrue(human.x < 7.0, "a human was held by the ring: " + human);

        helper.setBlock(new BlockPos(9, 1, 8), Blocks.AIR);
        Vec3 out = leave(helper, vampire, 1, 0);
        helper.assertTrue(out.x > 9.2, "the vampire is still held with the east piece gone: " + out);
        helper.succeed();
    }

    /** Puts {@code e} in the middle of the ring and moves it 3 blocks along (dx, dz); returns where it ends, relative to the test. */
    private static Vec3 leave(GameTestHelper helper, Entity e, int dx, int dz) {
        e.setPos(helper.absoluteVec(new Vec3(8.5, 1, 8.5)));
        e.setOnGround(false);
        e.move(MoverType.SELF, new Vec3(dx * 3, 0, dz * 3));
        return helper.relativeVec(e.position());
    }
}

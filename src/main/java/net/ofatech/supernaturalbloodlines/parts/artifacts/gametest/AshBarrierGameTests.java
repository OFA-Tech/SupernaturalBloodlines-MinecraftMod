package net.ofatech.supernaturalbloodlines.parts.artifacts.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.ash.AshColumns;
import net.ofatech.supernaturalbloodlines.parts.artifacts.AshBarrier;
import net.ofatech.supernaturalbloodlines.parts.artifacts.MountainAsh;
import net.ofatech.supernaturalbloodlines.parts.artifacts.block.MountainAshLineBlock;

/**
 * The dome (R482). A ring of line blocks on the cells x 6 to 10, z 6 to 10 (its inside is x 7 to 9) of the 16x10x16 template {@code tall}.
 * A fake player does not tick, so every test moves the entity like the game does (one {@code move} per tick) and calls
 * {@link AshBarrier#checkNow} after each.
 */
@PrefixGameTestTemplate(false)
public final class AshBarrierGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final Vec3 INSIDE_EAST = new Vec3(9.5, 1, 8.5);

    private AshBarrierGameTests() {
    }

    /** A flat floor, free air above it, and a ring of floor lines on the edge of the square x 6 to 10, z 6 to 10. */
    public static void ring(GameTestHelper helper) {
        for (int x = 3; x <= 13; x++) {
            for (int z = 3; z <= 13; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 8; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
        for (int i = 6; i <= 10; i++) {
            for (BlockPos p : new BlockPos[] {new BlockPos(i, 1, 6), new BlockPos(i, 1, 10), new BlockPos(6, 1, i), new BlockPos(10, 1, i)}) {
                helper.setBlock(p, MountainAsh.LINE.get());
            }
        }
    }

    /** One tick of a mover: its own velocity, a gravity step like the game's, and the barrier's check. Returns the velocity for the next tick. */
    static Vec3 tick(LivingEntity e, Vec3 v, boolean[] putBack) {
        e.move(MoverType.SELF, v);
        if (AshBarrier.checkNow(e)) {
            putBack[0] = true;
            return e.getDeltaMovement();
        }
        return new Vec3(v.x * 0.98, (v.y - 0.08) * 0.98, v.z * 0.98);
    }

    /** Puts {@code e} on the ground at {@code from}, lets the barrier see it there, then flies it with {@code v} for {@code ticks}. Returns whether it was put back. */
    public static boolean fly(GameTestHelper helper, LivingEntity e, Vec3 from, Vec3 v, int ticks) {
        e.setPos(helper.absoluteVec(from));
        e.setOnGround(false);
        AshBarrier.checkNow(e);
        boolean[] back = {false};
        for (int i = 0; i < ticks; i++) {
            v = tick(e, v, back);
        }
        return back[0];
    }

    public static double x(GameTestHelper helper, LivingEntity e) {
        return helper.relativeVec(e.position()).x;
    }

    /** A jump far higher than the ring's walls: the same upward speed as a boosted werewolf leap. */
    public static final Vec3 HIGH_JUMP_EAST = new Vec3(0.25, 0.9, 0);

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aVampireCannotJumpOutOfAClosedRing(GameTestHelper helper) {
        ring(helper);
        ServerPlayer human = MountainAshGameTests.player(helper);
        fly(helper, human, INSIDE_EAST, HIGH_JUMP_EAST, 30);
        helper.assertTrue(x(helper, human) > 11, "setup: the jump does not clear the ring, so it proves nothing: ended at x " + x(helper, human));

        ServerPlayer vampire = MountainAshGameTests.vampirePlayer(helper);
        int hints = AshBarrier.hintsSent();
        boolean back = fly(helper, vampire, INSIDE_EAST, HIGH_JUMP_EAST, 30);
        helper.assertTrue(back, "the barrier never put the vampire back");
        helper.assertTrue(x(helper, vampire) < 10.0, "the vampire left the ring: ended at x " + x(helper, vampire));
        helper.assertTrue(AshBarrier.hintsSent() > hints, "the player was shown no hint");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aVampireCannotJumpIntoAClosedRing(GameTestHelper helper) {
        ring(helper);
        ServerPlayer vampire = MountainAshGameTests.vampirePlayer(helper);
        boolean back = fly(helper, vampire, new Vec3(11.8, 1, 8.5), new Vec3(-0.25, 0.9, 0), 30);
        helper.assertTrue(back && x(helper, vampire) > 11.0, "the vampire got in: ended at x " + x(helper, vampire));
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aVampireCannotWalkOutOfAClosedRing(GameTestHelper helper) {
        ring(helper);
        ServerPlayer vampire = MountainAshGameTests.vampirePlayer(helper);
        fly(helper, vampire, INSIDE_EAST, new Vec3(0.2, 0, 0), 20);
        helper.assertTrue(x(helper, vampire) < 10.0, "the vampire walked out: ended at x " + x(helper, vampire));
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aHumanAndAWitchPassARingBothWays(GameTestHelper helper) {
        ring(helper);
        ServerPlayer human = MountainAshGameTests.player(helper);
        boolean back = fly(helper, human, INSIDE_EAST, new Vec3(0.2, 0, 0), 20);
        helper.assertTrue(!back && x(helper, human) > 11, "a human was held: ended at x " + x(helper, human));
        ServerPlayer witch = MountainAshGameTests.player(helper);
        net.ofatech.supernaturalbloodlines.core.BloodlineAccess.set(witch, net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState.NONE.toBuilder()
                .species(net.ofatech.supernaturalbloodlines.core.bloodline.Species.WITCH).build());
        back = fly(helper, witch, new Vec3(11.8, 1, 8.5), new Vec3(-0.2, 0, 0), 20);
        helper.assertTrue(!back && x(helper, witch) < 9, "a witch was held: ended at x " + x(helper, witch));
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aBrokenRingLetsAVampireThrough(GameTestHelper helper) {
        ring(helper);
        ServerPlayer vampire = MountainAshGameTests.vampirePlayer(helper);
        vampire.setPos(helper.absoluteVec(INSIDE_EAST));
        AshBarrier.checkNow(vampire);
        helper.setBlock(new BlockPos(10, 1, 8), Blocks.AIR);
        boolean back = fly(helper, vampire, INSIDE_EAST, new Vec3(0.2, 0, 0), 20);
        helper.assertTrue(!back && x(helper, vampire) > 11, "the vampire is held by a ring with a piece gone: ended at x " + x(helper, vampire));
        helper.setBlock(new BlockPos(10, 1, 8), MountainAsh.LINE.get());
        ServerPlayer again = MountainAshGameTests.vampirePlayer(helper);
        fly(helper, again, INSIDE_EAST, HIGH_JUMP_EAST, 30);
        helper.assertTrue(x(helper, again) < 10.0, "the mended ring does not hold: ended at x " + x(helper, again));
        helper.succeed();
    }

    /** A line of ten cells, nothing around it: it stops walking, a jump of a vampire's size and a very high one. */
    @GameTest(template = "tall", templateNamespace = NS)
    public static void anOpenLineStillStopsWalkingAndJumping(GameTestHelper helper) {
        MountainAshGameTests.lay(helper);
        for (int z = 0; z < 3; z++) {
            helper.setBlock(new BlockPos(7, 1, z), MountainAsh.LINE.get());
        }
        ServerPlayer walker = MountainAshGameTests.vampirePlayer(helper);
        fly(helper, walker, new Vec3(4.5, 1, 1.5), new Vec3(0.2, 0, 0), 30);
        helper.assertTrue(x(helper, walker) < 7.0, "a vampire walked over an open line: ended at x " + x(helper, walker));

        ServerPlayer jumper = MountainAshGameTests.vampirePlayer(helper);
        boolean back = fly(helper, jumper, new Vec3(6.4, 1, 1.5), new Vec3(0.25, 0.9, 0), 30);
        helper.assertTrue(back && x(helper, jumper) < 7.0, "a high jump cleared an open line: ended at x " + x(helper, jumper));

        ServerPlayer human = MountainAshGameTests.player(helper);
        back = fly(helper, human, new Vec3(6.4, 1, 1.5), new Vec3(0.25, 0.9, 0), 30);
        helper.assertTrue(!back && x(helper, human) > 8.0, "a human was stopped by an open line: ended at x " + x(helper, human));
        helper.succeed();
    }

    /** A dash faster than a block a tick would skip the line's own column; the way between two ticks is checked too. */
    @GameTest(template = "tall", templateNamespace = NS)
    public static void aDashOverAnOpenLineIsPutBack(GameTestHelper helper) {
        MountainAshGameTests.lay(helper);
        ServerPlayer dasher = MountainAshGameTests.vampirePlayer(helper);
        dasher.setPos(helper.absoluteVec(new Vec3(6.2, 4, 1.5)));
        AshBarrier.checkNow(dasher);
        dasher.setPos(helper.absoluteVec(new Vec3(8.4, 4, 1.5)));
        helper.assertTrue(AshBarrier.checkNow(dasher) && x(helper, dasher) < 7.0, "a dash over the line was not put back: x " + x(helper, dasher));
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void anEnderPearlAcrossTheRingFails(GameTestHelper helper) {
        ring(helper);
        ServerPlayer vampire = MountainAshGameTests.vampirePlayer(helper);
        vampire.setPos(helper.absoluteVec(INSIDE_EAST));
        AshBarrier.checkNow(vampire);
        helper.assertTrue(pearl(helper, vampire, new Vec3(13.5, 1, 8.5)).isCanceled(), "a vampire's pearl landed outside the ring");
        helper.assertTrue(pearl(helper, vampire, new Vec3(10.5, 1, 8.5)).isCanceled(), "a vampire's pearl landed on the line");
        helper.assertTrue(!pearl(helper, vampire, new Vec3(8.5, 1, 7.5)).isCanceled(), "a pearl inside the ring was refused");

        ServerPlayer outside = MountainAshGameTests.vampirePlayer(helper);
        outside.setPos(helper.absoluteVec(new Vec3(12.5, 1, 8.5)));
        AshBarrier.checkNow(outside);
        helper.assertTrue(pearl(helper, outside, new Vec3(8.5, 1, 8.5)).isCanceled(), "a vampire's pearl landed inside the ring");

        ServerPlayer human = MountainAshGameTests.player(helper);
        human.setPos(helper.absoluteVec(INSIDE_EAST));
        helper.assertTrue(!pearl(helper, human, new Vec3(13.5, 1, 8.5)).isCanceled(), "a human's pearl was refused");
        helper.succeed();
    }

    private static EntityTeleportEvent.EnderPearl pearl(GameTestHelper helper, ServerPlayer player, Vec3 to) {
        Vec3 abs = helper.absoluteVec(to);
        ThrownEnderpearl pearl = new ThrownEnderpearl(helper.getLevel(), player);
        EntityTeleportEvent.EnderPearl event = new EntityTeleportEvent.EnderPearl(player, abs.x, abs.y, abs.z, pearl, 5.0f, BlockHitResult.miss(abs, Direction.UP, BlockPos.containing(abs)));
        NeoForge.EVENT_BUS.post(event);
        return event;
    }

    /** The east side of the ring is a coat on the face of a pillar, the north side a coat under a ceiling: both count as pieces of the loop. */
    @GameTest(template = "tall", templateNamespace = NS)
    public static void wallAndCeilingCoatsCloseTheDomeToo(GameTestHelper helper) {
        ring(helper);
        helper.setBlock(new BlockPos(10, 1, 8), Blocks.AIR);
        helper.setBlock(new BlockPos(11, 1, 8), Blocks.STONE);
        helper.setBlock(new BlockPos(10, 1, 8), MountainAsh.LINE.get().defaultBlockState().setValue(MountainAshLineBlock.FLOOR, false)
                .setValue(MountainAshLineBlock.faceProperty(Direction.EAST), true));
        helper.assertTrue(helper.getBlockState(new BlockPos(10, 1, 8)).is(MountainAsh.LINE.get()), "setup: the coat did not stay: " + helper.getBlockState(new BlockPos(10, 1, 8)));
        helper.setBlock(new BlockPos(8, 2, 6), Blocks.AIR);
        helper.setBlock(new BlockPos(8, 1, 6), Blocks.AIR);
        helper.setBlock(new BlockPos(8, 3, 6), Blocks.STONE);
        helper.setBlock(new BlockPos(8, 2, 6), MountainAsh.LINE.get().defaultBlockState().setValue(MountainAshLineBlock.FLOOR, false)
                .setValue(MountainAshLineBlock.faceProperty(Direction.UP), true));
        helper.assertTrue(helper.getBlockState(new BlockPos(8, 2, 6)).is(MountainAsh.LINE.get()), "setup: the ceiling coat did not stay");

        AshColumns cols = AshBarrier.columns(helper.getLevel());
        BlockPos middle = helper.absolutePos(new BlockPos(8, 1, 8));
        helper.assertTrue(cols != null && cols.insideAnyRing(middle.getX(), middle.getZ()), "the ring with a wall coat and a ceiling coat is not closed");
        ServerPlayer vampire = MountainAshGameTests.vampirePlayer(helper);
        fly(helper, vampire, INSIDE_EAST, HIGH_JUMP_EAST, 30);
        helper.assertTrue(x(helper, vampire) < 10.0, "the vampire left a ring closed with coats: ended at x " + x(helper, vampire));

        helper.setBlock(new BlockPos(11, 1, 8), Blocks.AIR);
        helper.assertTrue(!AshBarrier.insideRing(helper.getLevel(), middle), "the ring stayed closed with its coat piece gone");
        helper.succeed();
    }
}

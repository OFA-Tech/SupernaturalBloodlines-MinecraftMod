package net.ofatech.supernaturalbloodlines.compat.waystones;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.AshBarrierGameTests;
import net.ofatech.supernaturalbloodlines.parts.artifacts.gametest.MountainAshGameTests;

/**
 * R624: a warp is refused across a closed mountain ash ring for a creature the ash holds, both ways, and a human or a witch is let through. Needs Vampirism
 * (the artifacts part), so {@link net.ofatech.supernaturalbloodlines.compat.CompatGameTests} registers it only with both mods.
 */
@PrefixGameTestTemplate(false)
public final class WaystonesAshGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private WaystonesAshGameTests() {
    }

    /** A vampire inside the template's closed ring is warped to a waystone outside it (the waystone of the stand-in is at (2, 1, 2), outside). */
    @GameTest(template = "tall", templateNamespace = NS)
    public static void aVampireInsideARingCannotWarpOut(GameTestHelper helper) {
        AshBarrierGameTests.ring(helper);
        ServerPlayer vampire = MountainAshGameTests.vampirePlayer(helper);
        vampire.moveTo(helper.absoluteVec(new Vec3(9.5, 1, 8.5)));
        helper.assertTrue(WaystonesGameTests.refused(helper, vampire), "a vampire warped out of a closed ring");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aVampireOutsideARingCannotWarpIn(GameTestHelper helper) {
        AshBarrierGameTests.ring(helper);
        ServerPlayer vampire = MountainAshGameTests.vampirePlayer(helper);
        vampire.moveTo(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
        // the stand-in waystone is outside the ring too: a warp from outside to outside crosses nothing
        helper.assertTrue(!WaystonesGameTests.refused(helper, vampire), "a vampire outside a ring was refused a warp that crosses no ring");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aHumanWarpsOutOfARing(GameTestHelper helper) {
        AshBarrierGameTests.ring(helper);
        ServerPlayer human = MountainAshGameTests.player(helper);
        human.moveTo(helper.absoluteVec(new Vec3(9.5, 1, 8.5)));
        helper.assertTrue(!WaystonesGameTests.refused(helper, human), "a human was held by the ring");
        helper.succeed();
    }
}

package net.ofatech.supernaturalbloodlines.compat.waystones;

import java.lang.reflect.Proxy;
import java.util.UUID;
import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystoneTeleportContext;
import net.blay09.mods.waystones.api.WaystonesAPI;
import net.blay09.mods.waystones.api.event.WaystoneTeleportEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.shared.supernatural.WorldNowHook;
import net.ofatech.supernaturalbloodlines.shared.teleport.TeleportGuard;

/**
 * R624: a Waystones warp is refused in a boss fight and mid-rite, and never for a creative player. Links Waystones and Balm, so {@link
 * net.ofatech.supernaturalbloodlines.compat.CompatGameTests} registers it only when Waystones is loaded. The warp is the real event, fired through Balm, on a
 * real teleport context; the waystone is a stand-in for the public interface (Waystones makes its own only when a block is placed).
 */
@PrefixGameTestTemplate(false)
public final class WaystonesGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private WaystonesGameTests() {
    }

    static Waystone waystone(GameTestHelper helper) {
        UUID uid = UUID.randomUUID();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        return (Waystone) Proxy.newProxyInstance(Waystone.class.getClassLoader(), new Class<?>[] {Waystone.class}, (proxy, method, args) -> switch (method.getName()) {
            case "getDimension" -> helper.getLevel().dimension();
            case "getPos" -> pos;
            case "getWaystoneUid" -> uid;
            case "isValid" -> true;
            case "hashCode" -> uid.hashCode();
            case "equals" -> proxy == args[0];
            case "toString" -> "test waystone";
            default -> method.getReturnType() == boolean.class ? (Object) false : method.getReturnType() == int.class ? (Object) 0 : null;
        });
    }

    /** Fires the event Waystones fires before a warp, and says whether a listener cancelled it. */
    static boolean refused(GameTestHelper helper, ServerPlayer p) {
        WaystoneTeleportContext context = WaystonesAPI.createUnboundTeleportContext(p, waystone(helper));
        WaystoneTeleportEvent.Pre event = new WaystoneTeleportEvent.Pre(context);
        Balm.getEvents().fireEvent(event);
        return event.isCanceled();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWarpWithNothingInTheWayIsNotRefused(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        helper.assertTrue(!refused(helper, p), "a warp was refused with no boss, rite or ring");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBossFightRefusesAWarp(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        var installed = WorldNowHook.bossNearSource();
        WorldNowHook.setBossNear(who -> new WorldNowHook.BossNear(WorldNowHook.BossNear.STANDING, ""));
        try {
            helper.assertTrue(refused(helper, p), "a warp out of a boss fight was allowed");
            WorldNowHook.setBossNear(who -> new WorldNowHook.BossNear(WorldNowHook.BossNear.FALLEN, ""));
            helper.assertTrue(!refused(helper, p), "a warp beside a fallen Original was refused: it is not a fight");
        } finally {
            WorldNowHook.setBossNear(installed);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRunningRiteRefusesAWarp(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        var installed = TeleportGuard.riteSource();
        TeleportGuard.setRiteSource(who -> who == p);
        try {
            helper.assertTrue(refused(helper, p), "a warp out of a running rite was allowed");
            helper.assertTrue(!refused(helper, TestPlayers.create(helper)), "a warp of someone not in the rite was refused");
        } finally {
            TeleportGuard.setRiteSource(installed);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aCreativePlayerIsNeverRefused(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.create(helper);
        p.setGameMode(GameType.CREATIVE);
        var installed = WorldNowHook.bossNearSource();
        WorldNowHook.setBossNear(who -> new WorldNowHook.BossNear(WorldNowHook.BossNear.STANDING, ""));
        try {
            helper.assertTrue(!refused(helper, p), "a creative player was refused");
        } finally {
            WorldNowHook.setBossNear(installed);
        }
        helper.succeed();
    }
}

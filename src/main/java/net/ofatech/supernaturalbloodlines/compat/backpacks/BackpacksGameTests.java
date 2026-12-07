package net.ofatech.supernaturalbloodlines.compat.backpacks;

import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.backpack;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.carry;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.drop;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.human;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.inside;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.item;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.onTheGround;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.tickUpgrades;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.upgraded;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.vampire;
import static net.ofatech.supernaturalbloodlines.compat.backpacks.BackpackKit.wear;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.MountainAsh;
import net.ofatech.supernaturalbloodlines.parts.artifacts.VervainRules;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModBlocks;

/**
 * R660 to R663 with a real Sophisticated Backpacks (Vampirism side; the Werewolves side is {@link BackpacksWerewolfGameTests}). Every test that says what a
 * vampire cannot do first shows that a human with the same backpack can, so the upgrade is known to work in the test.
 */
@PrefixGameTestTemplate(false)
public final class BackpacksGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private BackpacksGameTests() {
    }

    private static boolean weak(ServerPlayer p) {
        return p.hasEffect(MobEffects.WEAKNESS);
    }

    // ---- R660: what a carried backpack holds is carried ----

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aJarInAWornBackpackWeakensAVampire(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        wear(vampire, backpack(new ItemStack(MountainAsh.JAR.get())));
        Touch.scan(vampire);
        helper.assertTrue(weak(vampire), "a jar inside a worn backpack did not weaken a vampire");
        ServerPlayer human = human(helper);
        wear(human, backpack(new ItemStack(MountainAsh.JAR.get())));
        Touch.scan(human);
        helper.assertTrue(!weak(human), "a human felt the jar in a backpack");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aJarInABackpackInThePackWeakensAVampire(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        carry(vampire, backpack(new ItemStack(MountainAsh.JAR.get())));
        Touch.scan(vampire);
        helper.assertTrue(weak(vampire), "a jar inside a backpack in the pack did not weaken a vampire");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aJarInABackpackInABackpackWeakensAVampire(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        ItemStack inner = backpack(new ItemStack(MountainAsh.JAR.get()));
        wear(vampire, backpack(inner));
        Touch.scan(vampire);
        helper.assertTrue(weak(vampire), "a jar two backpacks deep did not weaken a vampire");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void anEmptyOrUnopenedBackpackIsNothing(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        wear(vampire, new ItemStack(net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems.BACKPACK.get()));
        carry(vampire, backpack());
        Touch.scan(vampire);
        helper.assertTrue(!weak(vampire) && vampire.getHealth() >= 19.99f, "an empty backpack hurt a vampire");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aJarInAPlacedBackpackIsStorage(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        BlockPos at = new BlockPos(5, 1, 1);
        helper.setBlock(at, ModBlocks.BACKPACK.get());
        BackpackBlockEntity be = (BackpackBlockEntity) helper.getBlockEntity(at);
        be.setBackpack(backpack(new ItemStack(MountainAsh.JAR.get()), new ItemStack(MountainAsh.DUST.get(), 4)));
        Touch.scan(vampire);
        helper.assertTrue(!weak(vampire) && vampire.getHealth() >= 19.99f, "a placed backpack weighed on a vampire next to it");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void looseAshInACarriedBackpackIsDroppedAndBurns(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        ItemStack bp = backpack(new ItemStack(Items.STICK, 2), new ItemStack(MountainAsh.DUST.get(), 5));
        carry(vampire, bp);
        Touch.scan(vampire);
        helper.assertTrue(inside(bp, MountainAsh.DUST.get()) == 0, "the ash stayed in the backpack: " + inside(bp, MountainAsh.DUST.get()));
        helper.assertTrue(inside(bp, Items.STICK) == 2, "something else left the backpack");
        helper.assertTrue(onTheGround(helper, vampire, MountainAsh.DUST.get()) == 5, "the ash was not dropped: " + onTheGround(helper, vampire, MountainAsh.DUST.get()));
        helper.assertTrue(Math.abs(20f - vampire.getHealth() - 2.0f) < 0.25f, "the vampire did not take the burn: " + vampire.getHealth());
        ServerPlayer human = human(helper);
        ItemStack mine = backpack(new ItemStack(MountainAsh.DUST.get(), 5));
        carry(human, mine);
        Touch.scan(human);
        helper.assertTrue(inside(mine, MountainAsh.DUST.get()) == 5 && human.getHealth() >= 19.99f, "a human lost the ash in a backpack");
        helper.succeed();
    }

    // ---- R661: a backpack does not take ash for an ash-bound player ----

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aPickupUpgradeTakesAshForAHuman(GameTestHelper helper) {
        ServerPlayer human = human(helper);
        ItemStack bp = upgraded(backpack(), item("sophisticatedbackpacks:pickup_upgrade"));
        wear(human, bp);
        ItemEntity dust = drop(helper, human, MountainAsh.DUST.get(), 3);
        dust.playerTouch(human);
        helper.assertTrue(inside(bp, MountainAsh.DUST.get()) == 3, "control: the pickup upgrade did not take ash for a human (in the backpack: " + inside(bp, MountainAsh.DUST.get()) + ")");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aPickupUpgradeDoesNotTakeAshForAVampire(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        ItemStack bp = upgraded(backpack(), item("sophisticatedbackpacks:pickup_upgrade"));
        wear(vampire, bp);
        ItemEntity dust = drop(helper, vampire, MountainAsh.DUST.get(), 3);
        dust.playerTouch(vampire);
        helper.assertTrue(inside(bp, MountainAsh.DUST.get()) == 0 && !dust.isRemoved() && dust.getItem().getCount() == 3,
                "the pickup upgrade took ash for a vampire (in the backpack: " + inside(bp, MountainAsh.DUST.get()) + ", on the ground: " + dust.getItem().getCount() + ")");
        // anything else it still takes
        ItemEntity sticks = drop(helper, vampire, Items.STICK, 2);
        sticks.playerTouch(vampire);
        helper.assertTrue(inside(bp, Items.STICK) == 2, "the pickup upgrade stopped taking other items for a vampire");
        helper.succeed();
    }

    private static void tickFor(GameTestHelper helper, int ticks, Runnable each) {
        for (int i = 1; i <= ticks; i++) {
            helper.runAfterDelay(i, each);
        }
    }

    @GameTest(template = "tall", templateNamespace = NS, timeoutTicks = 120)
    public static void aMagnetUpgradeTakesAshForAHuman(GameTestHelper helper) {
        ServerPlayer human = human(helper);
        ItemStack bp = upgraded(backpack(), item("sophisticatedbackpacks:magnet_upgrade"));
        wear(human, bp);
        ItemEntity dust = drop(helper, human, MountainAsh.DUST.get(), 3);
        tickFor(helper, 26, () -> tickUpgrades(human, bp));
        helper.runAfterDelay(28, () -> {
            helper.assertTrue(inside(bp, MountainAsh.DUST.get()) == 3, "control: the magnet upgrade did not take ash for a human (in the backpack: " + inside(bp, MountainAsh.DUST.get())
                    + ", the ash: removed " + dust.isRemoved() + " x" + dust.getItem().getCount() + " at " + dust.position() + ", the human at " + human.position()
                    + ")");
            helper.succeed();
        });
    }

    @GameTest(template = "tall", templateNamespace = NS, timeoutTicks = 120)
    public static void aMagnetUpgradeDoesNotTakeAshForAVampire(GameTestHelper helper) {
        ServerPlayer vampire = vampire(helper);
        ItemStack bp = upgraded(backpack(), item("sophisticatedbackpacks:magnet_upgrade"));
        wear(vampire, bp);
        drop(helper, vampire, MountainAsh.DUST.get(), 3);
        drop(helper, vampire, Items.STICK, 2);
        tickFor(helper, 26, () -> tickUpgrades(vampire, bp));
        helper.runAfterDelay(28, () -> {
            helper.assertTrue(inside(bp, MountainAsh.DUST.get()) == 0, "the magnet upgrade took ash for a vampire: " + inside(bp, MountainAsh.DUST.get()));
            helper.assertTrue(inside(bp, Items.STICK) == 2, "the magnet upgrade stopped taking other items for a vampire: " + inside(bp, Items.STICK));
            helper.succeed();
        });
    }

    @GameTest(template = "tall", templateNamespace = NS, timeoutTicks = 120)
    public static void aPlacedBackpacksMagnetStillTakesAsh(GameTestHelper helper) {
        BlockPos at = new BlockPos(5, 1, 1);
        helper.setBlock(at, ModBlocks.BACKPACK.get());
        BackpackBlockEntity be = (BackpackBlockEntity) helper.getBlockEntity(at);
        ItemStack bp = upgraded(backpack(), item("sophisticatedbackpacks:magnet_upgrade"));
        be.setBackpack(bp);
        ServerPlayer vampire = vampire(helper);
        ItemEntity dust = drop(helper, vampire, MountainAsh.DUST.get(), 3);
        tickFor(helper, 26, () -> BackpackKit.tick(be.getBackpackWrapper(), null, helper.getLevel(), helper.absolutePos(at)));
        helper.runAfterDelay(28, () -> {
            helper.assertTrue(dust.isRemoved() || dust.getItem().isEmpty(), "a placed backpack is storage: its magnet took no ash (still on the ground: " + dust.getItem().getCount() + ")");
            helper.succeed();
        });
    }

    // ---- R662: the feeding upgrade ----

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aFeedingUpgradeFeedsAHuman(GameTestHelper helper) {
        ServerPlayer human = human(helper);
        human.getFoodData().setFoodLevel(10);
        ItemStack bp = upgraded(backpack(new ItemStack(Items.COOKED_BEEF, 8)), item("sophisticatedbackpacks:feeding_upgrade"));
        wear(human, bp);
        tickUpgrades(human, bp);
        helper.assertTrue(inside(bp, Items.COOKED_BEEF) < 8, "control: the feeding upgrade did not feed a hungry human");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void aFeedingUpgradeDoesNotFeedADesiccatedPlayer(GameTestHelper helper) {
        ServerPlayer p = human(helper);
        p.getFoodData().setFoodLevel(10);
        p.addEffect(new MobEffectInstance(ArtifactItems.DESICCATED, 600));
        ItemStack bp = upgraded(backpack(new ItemStack(Items.COOKED_BEEF, 8)), item("sophisticatedbackpacks:feeding_upgrade"));
        wear(p, bp);
        tickUpgrades(p, bp);
        helper.assertTrue(inside(bp, Items.COOKED_BEEF) == 8, "the feeding upgrade fed a desiccated player: " + inside(bp, Items.COOKED_BEEF) + " left of 8");
        helper.succeed();
    }

    // ---- R663: a backpack is not a place to wear or hold ----

    @GameTest(template = "tall", templateNamespace = NS)
    public static void vervainInABackpackDoesNotProtect(GameTestHelper helper) {
        ServerPlayer p = human(helper);
        wear(p, backpack(new ItemStack(ArtifactItems.VERVAIN.get())));
        carry(p, backpack(new ItemStack(ArtifactItems.VERVAIN.get())));
        helper.assertTrue(!VervainRules.protects(p), "vervain inside a backpack protected");
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(ArtifactItems.VERVAIN.get()));
        helper.assertTrue(VervainRules.protects(p), "control: vervain in the offhand does not protect");
        helper.succeed();
    }
}

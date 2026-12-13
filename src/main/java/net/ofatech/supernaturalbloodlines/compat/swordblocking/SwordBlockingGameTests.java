package net.ofatech.supernaturalbloodlines.compat.swordblocking;

import java.lang.reflect.Method;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;

/**
 * Sword Blocking Mechanics with the real jar (the addon GameTest run, {@code -PaddonJars} with SBM and puzzleslib): a right-click goes through the server's own use path,
 * so SBM's event and our redirect of its tag checks both run. Registered only when SBM is loaded; SBM and puzzleslib are reached by reflection only.
 */
@PrefixGameTestTemplate(false)
public final class SwordBlockingGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String HANDLER = "fuzs.swordblockingmechanics.handler.SwordBlockingHandler";

    private SwordBlockingGameTests() {
    }

    /** SBM's own "this player is blocking with a sword now", the answer its damage, knockback, pose and slowdown read. */
    private static boolean sbmBlocking(ServerPlayer p) throws ReflectiveOperationException {
        Method m = Class.forName(HANDLER).getMethod("isActiveItemStackBlocking", net.minecraft.world.entity.player.Player.class);
        return (boolean) m.invoke(null, p);
    }

    /** SBM's right-click handler called straight: its result must be a real holder (never null), interrupting for a blocking sword and passing for an exempt one. */
    private static Object onUseItem(ServerPlayer p) throws ReflectiveOperationException {
        Method m = Class.forName(HANDLER).getMethod("onUseItem", net.minecraft.world.entity.player.Player.class, net.minecraft.world.level.Level.class, InteractionHand.class);
        return m.invoke(null, p, p.level(), InteractionHand.MAIN_HAND);
    }

    private static boolean interrupts(Object holder) throws ReflectiveOperationException {
        return (boolean) holder.getClass().getMethod("isInterrupt").invoke(holder);
    }

    /** Right-click with {@code stack} in the main hand, through the server's own path (the RightClickItem event SBM listens to, then the item's use). */
    private static ServerPlayer rightClick(GameTestHelper helper, ItemStack stack) {
        ServerPlayer p = TestPlayers.create(helper);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        p.gameMode.useItem(p, helper.getLevel(), stack, InteractionHand.MAIN_HAND);
        return p;
    }

    private static ItemStack item(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlainSwordStillBlocks(GameTestHelper helper) throws ReflectiveOperationException {
        ServerPlayer p = rightClick(helper, new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(p.isUsingItem() && sbmBlocking(p), "SBM no longer blocks with an iron sword: using " + p.isUsingItem());
        p.stopUsingItem();
        Object held = onUseItem(p);
        helper.assertTrue(held != null && interrupts(held), "SBM's handler did not interrupt for a sword: " + held);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aSwordWithItsOwnRightClickKeepsIt(GameTestHelper helper) throws ReflectiveOperationException {
        ItemStack blade = item("tensura:ice_blade");
        if (blade.isEmpty()) {
            helper.succeed();
            return;
        }
        helper.assertTrue(blade.is(net.minecraft.tags.ItemTags.SWORDS), "setup: Ice Blade is no longer a sword, so SBM would not touch it anyway");
        ServerPlayer p = rightClick(helper, blade);
        helper.assertTrue(!sbmBlocking(p), "SBM turned Ice Blade's right-click into a block");
        // its own use ran: Ice Blade charges as a spear (its own use animation), not as SBM's block
        helper.assertTrue(p.isUsingItem() && p.getUseItem().getUseAnimation() == net.minecraft.world.item.UseAnim.SPEAR, "Ice Blade's own right-click did not run: using " + p.isUsingItem());
        p.stopUsingItem();
        Object held = onUseItem(p);
        helper.assertTrue(held != null && !interrupts(held), "SBM's handler did not pass for Ice Blade (or returned null): " + held);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void thePhoenixSwordAndThePikeBlockAndTheStakesDoNot(GameTestHelper helper) throws ReflectiveOperationException {
        for (String id : new String[] {NS + ":phoenix_sword", NS + ":valet_pike"}) {
            ItemStack stack = item(id);
            helper.assertTrue(!stack.isEmpty(), id + " is not registered (is the id right?)");
            helper.assertTrue(sbmBlocking(rightClick(helper, stack)), id + " does not block");
        }
        for (String id : new String[] {NS + ":white_oak_stake", NS + ":mikaels_stake"}) {
            ItemStack stack = item(id);
            helper.assertTrue(!stack.isEmpty(), id + " is not registered");
            helper.assertTrue(!sbmBlocking(rightClick(helper, stack)), id + " blocks");
        }
        helper.succeed();
    }
}

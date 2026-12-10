package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IFactionPlayerHandler;
import de.teamlapen.werewolves.api.WReference;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.turning.TurningHandler;

/** The turning for a werewolf (review I1, M1). Registered only when Werewolves is loaded, so nothing here links it without. */
@PrefixGameTestTemplate(false)
public final class TurningWerewolfGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private TurningWerewolfGameTests() {
    }

    private static IFactionPlayerHandler handler(ServerPlayer p) {
        return VampirismAPI.factionPlayerHandler(p);
    }

    private static ServerPlayer wolf(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        helper.assertTrue(handler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        return p;
    }

    /** Owner 2026-12-10: every bottle can be drunk, so the werewolf's one bottle is used up (glass bottle back) and the click is taken over; it still does nothing to the turning. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void werewolfInTurningDrinksBottleForNothingAndStaysWerewolf(GameTestHelper helper) {
        ServerPlayer p = wolf(helper);
        try {
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().turningTicksLeft(9000).build());
            p.setItemInHand(InteractionHand.MAIN_HAND,
                    net.ofatech.supernaturalbloodlines.parts.species.gametest.BloodTestSupport.bloodBottle(2));
            var click = new PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND);
            NeoForge.EVENT_BUS.post(click);
            helper.assertTrue(click.isCanceled() && p.getMainHandItem().getCount() == 1 && p.getInventory().contains(new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE)),
                    "the click was not taken over, or one bottle was not used up for a werewolf: " + p.getMainHandItem());
            helper.assertTrue(handler(p).getCurrentFaction() == WReference.WEREWOLF_FACTION && BloodlineAccess.get(p).inTurning(), "the drink changed the werewolf or the turning");
            TurningHandler.drankHumanBlood(p);
            helper.assertTrue(handler(p).getCurrentFaction() == WReference.WEREWOLF_FACTION, "the werewolf is now " + handler(p).getCurrentFaction());
            helper.assertTrue(!BloodlineAccess.get(p).inTurning(), "the turning is still running");
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().turningTicksLeft(20).build());
            TurningHandler.secondPassed(p);
            helper.assertTrue(!p.isDeadOrDying(), "the werewolf was killed by the turning");
        } finally {
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void werewolfIsNotHumanLikeBlood(GameTestHelper helper) {
        ServerPlayer p = wolf(helper);
        helper.assertTrue(!TurningHandler.isHumanLikeBlood(p), "a werewolf is human-like blood");
        helper.succeed();
    }
}

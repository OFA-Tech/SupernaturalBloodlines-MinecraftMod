package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.actions.IAction;
import de.teamlapen.vampirism.api.event.ActionEvent;
import de.teamlapen.werewolves.api.WReference;
import de.teamlapen.werewolves.core.ModActions;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.appearance.Flare;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.shared.appearance.FlareService;

/**
 * The supernatural flare on the server (owner 2026-12-13): Werewolves' actions (through Vampirism's action event, the one place they fire), a hit, hunger on a hybrid's
 * blood bar, and the end after {@link Flare#HOLD_TICKS}. Needs Vampirism and Werewolves.
 */
@PrefixGameTestTemplate(false)
public final class FlareGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private FlareGameTests() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String werewolfAction(ServerPlayer p) {
        var event = new ActionEvent.ActionActivatedEvent(VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow(), (IAction) ModActions.RAGE.get(), 0, 0);
        NeoForge.EVENT_BUS.post(event);
        return " (event cancelled " + event.isCanceled() + ")";
    }

    private static ServerPlayer wolf(GameTestHelper helper, Species species) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 1), "could not make a werewolf");
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).thirst(20).build());
        return p;
    }

    /** A pure werewolf in human form uses a Werewolves action: its eyes flare (the rank iris and the glow), then calm down after the hold. */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = Flare.HOLD_TICKS + 80)
    public static void aPureWerewolfsActionFlaresItsEyesThenTheyCalm(GameTestHelper helper) {
        ServerPlayer p = wolf(helper, Species.NONE);
        helper.assertFalse(FlareService.flaring(p), "flaring before anything happened");
        String how = werewolfAction(p);
        helper.assertTrue(FlareService.flaring(p), "a Werewolves action did not flare the eyes" + how);
        helper.runAfterDelay(Flare.HOLD_TICKS + 20, () -> {
            helper.assertFalse(FlareService.flaring(p), "still flaring after the hold");
            VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
            helper.succeed();
        });
    }

    /** A hybrid's werewolf action flares its eyes (dark sclera and rank iris on the client). */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridsWerewolfActionFlares(GameTestHelper helper) {
        ServerPlayer p = wolf(helper, Species.HYBRID);
        String how = werewolfAction(p);
        helper.assertTrue(FlareService.flaring(p), "a hybrid's Werewolves action did not flare" + how);
        VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
        helper.succeed();
    }

    /** A hungry hybrid (its blood bar at the line or under) flares without doing anything; fed, it does not. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHungryHybridFlares(GameTestHelper helper) {
        ServerPlayer p = wolf(helper, Species.HYBRID);
        helper.assertFalse(FlareService.flaring(p), "a fed hybrid flares");
        BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().thirst(Flare.HUNGRY_AT).build());
        helper.assertTrue(FlareService.flaring(p), "a hybrid at " + Flare.HUNGRY_AT + " blood does not flare");
        VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
        helper.succeed();
    }

    /** Being hit is a fight: the eyes flare. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHitFlares(GameTestHelper helper) {
        ServerPlayer p = wolf(helper, Species.HYBRID);
        p.hurt(helper.getLevel().damageSources().generic(), 1f);
        helper.assertTrue(FlareService.flaring(p), "a hit did not flare");
        VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
        helper.succeed();
    }

    /** Owner 2026-12-14: a pure witch (no vampire or wolf side) flares on her witch powers (WitchCasting and the action dispatch call {@link FlareService#used}), then calms. */
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = Flare.HOLD_TICKS + 80)
    public static void aPureWitchsSpellFlaresHerEyesThenTheyCalm(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.WITCH).build());
        helper.assertFalse(FlareService.flaring(p), "a calm witch flares");
        FlareService.used(p);
        helper.assertTrue(FlareService.flaring(p), "a pure witch's spell did not flare her eyes");
        helper.runAfterDelay(Flare.HOLD_TICKS + 20, () -> {
            helper.assertFalse(FlareService.flaring(p), "still flaring after the hold");
            helper.succeed();
        });
    }

    /** Hunters: no change, a hunter's action never flares. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHunterNeverFlares(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(Species.HUNTER_OF_THE_FIVE).build());
        FlareService.used(p);
        helper.assertFalse(FlareService.flaring(p), "a hunter flares");
        helper.succeed();
    }

    /** No supernatural kind: nothing flares, whatever happens. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHumanNeverFlares(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createDuelist(helper);
        p.hurt(helper.getLevel().damageSources().generic(), 1f);
        FlareService.used(p);
        helper.assertFalse(FlareService.flaring(p), "a human flares");
        helper.succeed();
    }
}

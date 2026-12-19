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

    /**
     * Owner bug (jar 299DA365): with the Glow (flare) box off, a real shift into the beast and back must leave nothing on: after the hold the flare is off, and Werewolves'
     * human-form glow and the saved Eyes choice are as they were (nothing the client reads as the box).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @GameTest(template = "empty", templateNamespace = NS, timeoutTicks = Flare.HOLD_TICKS + 200)
    public static void aBeastShiftAndBackLeavesTheCalmEyes(GameTestHelper helper) {
        ServerPlayer p = wolf(helper, Species.NONE);
        // calm picks: Natural with a teal iris, the box off
        var teal = new net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice(java.util.Optional.of(java.util.List.of(net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.NATURAL)),
                net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.custom(0x20B2AA), 0, 0, 100, false);
        p.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.LOOKS, p.getData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.LOOKS)
                .with(net.ofatech.supernaturalbloodlines.core.raceform.Form.HUMAN, net.ofatech.supernaturalbloodlines.core.appearance.Slot.EYES, teal));
        var eyes = p.getData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.LOOKS);
        var glowBefore = net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.read(p, "HUMAN");
        // what Werewolves' beast form action does on the server: its activated event (the flare's trigger), then the form; leaving it sets NONE
        var wolf = VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow();
        NeoForge.EVENT_BUS.post(new ActionEvent.ActionActivatedEvent(wolf, (IAction) ModActions.BEAST_FORM.get(), 0, 0));
        setForm(wolf, de.teamlapen.werewolves.api.entities.werewolf.WerewolfForm.BEAST);
        helper.assertTrue(net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.current(p).filter("BEAST"::equals).isPresent(), "the shift did not happen");
        helper.runAfterDelay(20, () -> {
            setForm(wolf, de.teamlapen.werewolves.api.entities.werewolf.WerewolfForm.NONE);
            helper.assertTrue(net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.current(p).isEmpty(), "still in a form: " + net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.current(p));
        });
        helper.runAfterDelay(Flare.HOLD_TICKS + 60, () -> {
            helper.assertFalse(FlareService.flaring(p), "still flaring after the hold");
            helper.assertTrue(net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.read(p, "HUMAN").equals(glowBefore),
                    "Werewolves' human glow changed: " + glowBefore + " -> " + net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.read(p, "HUMAN"));
            helper.assertTrue(p.getData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.LOOKS).equals(eyes), "the saved look changed");
            VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
            helper.succeed();
        });
    }

    /** Werewolves' own form switch, as its form action calls it (WerewolfPlayer is reached by reflection: its base class is not on the compile path). */
    private static void setForm(Object wolf, de.teamlapen.werewolves.api.entities.werewolf.WerewolfForm form) {
        try {
            for (var m : wolf.getClass().getMethods()) {
                if (m.getName().equals("setForm") && m.getParameterCount() == 2) {
                    m.invoke(wolf, ModActions.BEAST_FORM.get(), form);
                    return;
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        throw new IllegalStateException("no setForm on " + wolf.getClass());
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

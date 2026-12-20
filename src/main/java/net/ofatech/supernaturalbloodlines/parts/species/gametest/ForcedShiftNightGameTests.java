package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.actions.IAction;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.event.ActionEvent;
import de.teamlapen.werewolves.api.WReference;
import de.teamlapen.werewolves.core.ModActions;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Lineage;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank;
import net.ofatech.supernaturalbloodlines.core.hud.MoonClock;
import net.ofatech.supernaturalbloodlines.parts.species.pack.LunarEclipse;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackMoonGift;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SireCall;
import net.ofatech.supernaturalbloodlines.shared.supernatural.TaskSignals;
import net.ofatech.supernaturalbloodlines.shared.werewolves.ForcedShift;
import net.ofatech.supernaturalbloodlines.shared.werewolves.MoonControl;

/**
 * The full-moon night as the player meets it (owner decisions of 2026-12-20): earned control holds the forced shift back and counts as surviving it (L-WOL-1b),
 * once a night with one message; the pack's gift does not count; a born wolf the coin spares is told once; and the HUD's state for each. Werewolves only.
 */
@PrefixGameTestTemplate(false)
public final class ForcedShiftNightGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final long NIGHT = 15_000;
    private static final Map<UUID, Integer> SURVIVED = new java.util.concurrent.ConcurrentHashMap<>();

    static {
        TaskSignals.addListener((p, id, amount, attrs) -> {
            if ("forced_shift_survived".equals(id)) {
                SURVIVED.merge(p.getUUID(), 1, Integer::sum);
            }
        });
    }

    private ForcedShiftNightGameTests() {
    }

    private static int survived(ServerPlayer p) {
        return SURVIVED.getOrDefault(p.getUUID(), 0);
    }

    private static LineTestPlayer wolf(GameTestHelper helper, Rank rank, Lineage lineage, Species species, UUID packAlpha, int level, double x) {
        LineTestPlayer p = LineTestPlayer.create(helper);
        p.setPos(helper.absoluteVec(new Vec3(x, 1, 1.5)));
        WolfState w = WolfState.NONE.toBuilder().lineage(lineage).rank(rank).geneRolled(true).protectPath(false)
                .packAlpha(packAlpha).betaSince(rank == Rank.BETA ? 1 : 0).build();
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().species(species).wolf(w).build());
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, level), "the test wolf could not join the werewolves");
        return p;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void unlock(GameTestHelper helper, ServerPlayer p, String skillId) {
        ISkill skill = VampirismRegistries.SKILL.get().get(ResourceLocation.parse(skillId));
        helper.assertTrue(skill != null, "no skill " + skillId);
        VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow().getSkillHandler().enableSkill(skill, true);
    }

    /** Werewolves' forced shift as it arrives: the beast form toggled from the player's own tick. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean forcedShiftCancelled(ServerPlayer p) {
        ForcedShift.enterTick(p);
        try {
            var event = new ActionEvent.ActionActivatedEvent(VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow(), (IAction) ModActions.BEAST_FORM.get(), 0, 0);
            NeoForge.EVENT_BUS.post(event);
            return event.isCanceled();
        } finally {
            ForcedShift.leaveTick(p);
        }
    }

    private static void online(ServerPlayer... players) {
        Map<UUID, ServerPlayer> map = new HashMap<>();
        for (ServerPlayer p : players) {
            map.put(p.getUUID(), p);
        }
        SireCall.overridePlayerLookup(map::get);
    }

    // the clock before the test: a full-moon night left behind doubles a witch's mana and ends the daylight of the tests after (they run on the same world)
    private static Long clockBefore;

    private static void night(MinecraftServer server, long day) {
        LunarEclipse.stop(server);
        LunarEclipse.resetRoll();
        if (clockBefore == null) {
            clockBefore = server.overworld().getDayTime();
        }
        server.overworld().setDayTime(day * 24_000 + NIGHT);
    }

    private static void clean(ServerPlayer... players) {
        SireCall.overridePlayerLookup(null);
        PackMoonGift.reset();
        if (clockBefore != null && players.length > 0) {
            players[0].server.overworld().setDayTime(clockBefore);
            clockBefore = null;
        }
        for (ServerPlayer p : players) {
            if (VampirismAPI.factionPlayerHandler(p).getCurrentFaction() != null) {
                VampirismAPI.factionPlayerHandler(p).leaveFaction(false);
            }
            BloodlineAccess.set(p, BloodlineState.NONE);
        }
    }

    /** A full-moon day (day % 8 == 0) on which the born coin of {@code id} comes up as {@code spared}. */
    private static long fullMoonDay(UUID id, boolean spared) {
        for (long day = 8; ; day += 8) {
            if (MoonControl.bornSparedOn(id, day) == spared) {
                return day;
            }
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anAlphaHoldsTheMoonBackAndThatCountsOnceANightWithOneMessage(GameTestHelper helper) {
        LineTestPlayer alpha = wolf(helper, Rank.ALPHA, Lineage.BITTEN, Species.NONE, null, 14, 1.5);
        unlock(helper, alpha, "werewolves:beast_form");
        try {
            night(helper.getLevel().getServer(), 8);
            helper.assertTrue(MoonControl.earned(alpha) == MoonControl.Control.FULL, "setup: the Alpha has " + MoonControl.earned(alpha));
            helper.assertTrue(ForcedShift.tonight(alpha) == MoonClock.State.CONTROLLED, "the HUD state of an Alpha is " + ForcedShift.tonight(alpha));
            // Werewolves retries every second all night
            for (int i = 0; i < 3; i++) {
                helper.assertTrue(forcedShiftCancelled(alpha), "the Alpha was forced to shift");
            }
            ForcedShift.watch(alpha);
            helper.assertTrue(survived(alpha) == 1, "surviving the forced shift was counted " + survived(alpha) + " times");
            helper.assertTrue(alpha.count(ForcedShift.HELD_MESSAGE) == 1, "the held-back message came " + alpha.count(ForcedShift.HELD_MESSAGE) + " times: " + alpha.heard());
            night(helper.getLevel().getServer(), 16);
            helper.assertTrue(forcedShiftCancelled(alpha), "the Alpha was forced to shift on the next full moon");
            helper.assertTrue(survived(alpha) == 2 && alpha.count(ForcedShift.HELD_MESSAGE) == 2, "the next full moon did not count once more: " + survived(alpha));
        } finally {
            clean(alpha);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void freeWillIsCountedByTheNightWatchSinceWerewolvesNeverForcesItsOwner(GameTestHelper helper) {
        LineTestPlayer owner = wolf(helper, Rank.OMEGA, Lineage.BITTEN, Species.NONE, null, 14, 1.5);
        unlock(helper, owner, "werewolves:beast_form");
        unlock(helper, owner, "werewolves:free_will");
        try {
            night(helper.getLevel().getServer(), 8);
            helper.assertTrue(ForcedShift.hasFreeWill(owner), "setup: free_will is not enabled");
            ForcedShift.watch(owner);
            ForcedShift.watch(owner);
            helper.assertTrue(survived(owner) == 1, "free_will on a full-moon night was counted " + survived(owner) + " times");
            helper.assertTrue(owner.count(ForcedShift.HELD_MESSAGE) == 1, "the held-back message came " + owner.count(ForcedShift.HELD_MESSAGE) + " times");
        } finally {
            clean(owner);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void thePackGiftHoldsTheMoonBackButDoesNotCount(GameTestHelper helper) {
        LineTestPlayer hybrid = wolf(helper, Rank.ALPHA, Lineage.BORN, Species.ORIGINAL_HYBRID, null, 8, 1.5);
        LineTestPlayer gifted = wolf(helper, Rank.BETA, Lineage.BITTEN, Species.NONE, hybrid.getUUID(), 8, 3.5);
        unlock(helper, gifted, "werewolves:beast_form");
        online(hybrid, gifted);
        try {
            night(helper.getLevel().getServer(), 8);
            helper.assertTrue(PackMoonGift.has(gifted) && MoonControl.earned(gifted) == MoonControl.Control.NONE, "setup: the member has no gift, or control of their own");
            helper.assertTrue(ForcedShift.tonight(gifted) == MoonClock.State.CONTROLLED, "the HUD state of a gifted member is " + ForcedShift.tonight(gifted));
            helper.assertTrue(forcedShiftCancelled(gifted), "the full moon forced the gifted member to shift");
            ForcedShift.watch(gifted);
            helper.assertTrue(survived(gifted) == 0, "the pack's gift counted as surviving the forced shift");
            helper.assertTrue(!gifted.received(ForcedShift.HELD_MESSAGE), "the gifted member was told their own control held: " + gifted.heard());
        } finally {
            clean(hybrid, gifted);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBornWolfTheMoonSparesIsToldOnceAndItDoesNotCount(GameTestHelper helper) {
        LineTestPlayer born = wolf(helper, Rank.OMEGA, Lineage.BORN, Species.NONE, null, 3, 1.5);
        unlock(helper, born, "werewolves:human_form");
        try {
            night(helper.getLevel().getServer(), fullMoonDay(born.getUUID(), true));
            helper.assertTrue(ForcedShift.tonight(born) == MoonClock.State.SPARED_TONIGHT, "the HUD state of a spared born wolf is " + ForcedShift.tonight(born));
            for (int i = 0; i < 3; i++) {
                helper.assertTrue(forcedShiftCancelled(born), "the coin spared the born wolf but the shift was forced");
            }
            ForcedShift.watch(born);
            helper.assertTrue(born.count(ForcedShift.SPARED_MESSAGE) == 1, "the spared message came " + born.count(ForcedShift.SPARED_MESSAGE) + " times: " + born.heard());
            helper.assertTrue(survived(born) == 0, "being spared counted as surviving the forced shift");
            night(helper.getLevel().getServer(), fullMoonDay(born.getUUID(), false));
            helper.assertTrue(ForcedShift.tonight(born) == MoonClock.State.WILL_SHIFT, "on a night the coin does not spare, the state is " + ForcedShift.tonight(born));
            helper.assertFalse(forcedShiftCancelled(born), "control: the forced shift was cancelled on a night the coin does not spare");
        } finally {
            clean(born);
        }
        helper.succeed();
    }

    /** An anchor halves a bitten wolf's forced shift with the born wolf's coin; fullMoonDay picks a night that coin spares. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBittenWolfWithAnAnchorIsSparedButThatDoesNotCount(GameTestHelper helper) {
        LineTestPlayer bitten = wolf(helper, Rank.OMEGA, Lineage.BITTEN, Species.NONE, null, 3, 1.5);
        unlock(helper, bitten, "werewolves:human_form");
        bitten.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COMPASS));
        try {
            night(helper.getLevel().getServer(), fullMoonDay(bitten.getUUID(), true));
            helper.assertTrue(MoonControl.forcedShiftHalved(bitten), "setup: the compass does not anchor the wolf");
            helper.assertTrue(ForcedShift.tonight(bitten) == MoonClock.State.SPARED_TONIGHT, "the HUD state of an anchored bitten wolf is " + ForcedShift.tonight(bitten));
            helper.assertTrue(forcedShiftCancelled(bitten), "the anchor's coin spared the wolf but the shift was forced");
            ForcedShift.watch(bitten);
            helper.assertTrue(survived(bitten) == 0, "an anchor's spare counted as surviving the forced shift");
            helper.assertTrue(!bitten.received(ForcedShift.HELD_MESSAGE), "the anchored wolf was told their own control held: " + bitten.heard());
            helper.assertTrue(bitten.count(ForcedShift.SPARED_MESSAGE) == 1, "the spared message came " + bitten.count(ForcedShift.SPARED_MESSAGE) + " times");
        } finally {
            clean(bitten);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aBornWolfsAnchorControlHoldsTheMoonAndCountsForControlledButNotForSurviving(GameTestHelper helper) {
        LineTestPlayer born = wolf(helper, Rank.OMEGA, Lineage.BORN, Species.NONE, null, 3, 1.5);
        unlock(helper, born, "werewolves:human_form");
        born.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COMPASS));
        try {
            night(helper.getLevel().getServer(), fullMoonDay(born.getUUID(), false));
            helper.assertTrue(MoonControl.earned(born) == MoonControl.Control.HALF, "the anchor's HALF no longer counts for the rung Controlled (L-WOL-3a): " + MoonControl.earned(born));
            helper.assertFalse(MoonControl.holdsOwnMoon(born), "the anchor counts as the wolf's own hold on the moon");
            helper.assertTrue(ForcedShift.tonight(born) == MoonClock.State.CONTROLLED, "the HUD state of an anchored born wolf is " + ForcedShift.tonight(born));
            helper.assertTrue(forcedShiftCancelled(born), "the anchored born wolf was forced to shift");
            ForcedShift.watch(born);
            helper.assertTrue(survived(born) == 0, "the anchor's control counted as surviving the forced shift");
            helper.assertTrue(!born.received(ForcedShift.HELD_MESSAGE), "the anchored wolf was told their own control held: " + born.heard());
        } finally {
            clean(born);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfWithNoFormIsToldToUnlockOne(GameTestHelper helper) {
        LineTestPlayer novice = wolf(helper, Rank.OMEGA, Lineage.BITTEN, Species.NONE, null, 1, 1.5);
        LineTestPlayer human = LineTestPlayer.create(helper);
        try {
            night(helper.getLevel().getServer(), 8);
            helper.assertTrue(ForcedShift.tonight(novice) == MoonClock.State.NO_FORM, "the HUD state of a werewolf with no form is " + ForcedShift.tonight(novice));
            helper.assertTrue(ForcedShift.tonight(human) == MoonClock.State.NONE, "a human has a moon state: " + ForcedShift.tonight(human));
            unlock(helper, novice, "werewolves:human_form");
            helper.assertTrue(ForcedShift.tonight(novice) == MoonClock.State.WILL_SHIFT, "with Human Form the state is " + ForcedShift.tonight(novice));
        } finally {
            clean(novice);
        }
        helper.succeed();
    }
}

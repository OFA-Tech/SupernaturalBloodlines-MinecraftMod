package net.ofatech.supernaturalbloodlines.parts.speciestensura.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.race.RaceHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.gametest.RecordingPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.turning.TurningHandler;
import net.ofatech.supernaturalbloodlines.parts.speciestensura.RaceSettled;

/** The Tensura side of the Ghoul (R20e): the race shown, and no evolution while a Ghoul. Needs species and species_tensura. */
@PrefixGameTestTemplate(false)
public final class GhoulTensuraGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final String NO_EVOLVE = "supernaturalbloodlines.turning.ghoul_no_evolve";

    private GhoulTensuraGameTests() {
    }

    private static void setRace(LivingEntity e, String id) {
        RaceAPI.getRaceFrom(e).setRace(ResourceLocation.parse(id), false);
    }

    private static String race(LivingEntity e) {
        return RaceAPI.getRaceFrom(e).getRace().map(r -> r.getRaceId().toString()).orElse("none");
    }

    /** A real Sanguinare finish: Vampirism's own effect code joins the faction. */
    private static void finishSanguinare(ServerPlayer p) {
        var sanguinare = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse("vampirism:sanguinare")).orElseThrow();
        p.addEffect(new MobEffectInstance(sanguinare, 100));
        sanguinare.value().applyEffectTick(p, 0);
    }

    private static boolean evolveTo(GameTestHelper helper, ServerPlayer p, String id) {
        ManasRace target = RaceAPI.getRaceRegistry().get(ResourceLocation.parse(id));
        helper.assertTrue(target != null, id + " is not a race");
        return RaceHelper.evolveRace(p, target, true);
    }

    private static void reset(ServerPlayer p) {
        BloodlineAccess.set(p, BloodlineState.NONE);
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanGhoulShowsGhoulRace(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            setRace(p, "tensura:human");
            finishSanguinare(p);
            helper.assertTrue(BloodlineAccess.get(p).ghoul(), "not a Ghoul");
            helper.assertTrue("tensura:ghoul".equals(race(p)), "race is " + race(p));
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == VReference.VAMPIRE_FACTION,
                    "not in the vampire faction");
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    /** Owner 2026-12-14: a slime (no human-like race on its line) is never infected and never turned by Sanguinare. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void slimeIsNeverTurnedBySanguinare(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        var sanguinare = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse("vampirism:sanguinare")).orElseThrow();
        try {
            setRace(p, "tensura:slime");
            helper.assertTrue(!p.addEffect(new MobEffectInstance(sanguinare, 100)) && !p.hasEffect(sanguinare), "a slime caught Sanguinare");
            // an infection caught before this rule still finishes: its join is refused and nothing is left
            // (forceAddEffect asks the same Applicable event, so the old infection is put straight in)
            p.getActiveEffectsMap().put(sanguinare, new MobEffectInstance(sanguinare, 100));
            sanguinare.value().applyEffectTick(p, 0);
            helper.assertTrue(!BloodlineAccess.get(p).ghoul(), "a slime became a Ghoul");
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == null, "a slime joined the vampires");
            helper.assertTrue("tensura:slime".equals(race(p)), "race is " + race(p));
            helper.assertTrue(p.received("supernaturalbloodlines.turning.sanguinare_not_human_like"), "the slime was not told");
        } catch (RuntimeException e) {
            reset(p);
            throw e;
        }
        helper.runAfterDelay(2, () -> {
            try {
                helper.assertTrue(!p.hasEffect(sanguinare), "the refused Sanguinare stayed on");
            } finally {
                reset(p);
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void elfGhoulKeepsRace(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            setRace(p, "tensura:elf");
            finishSanguinare(p);
            helper.assertTrue(BloodlineAccess.get(p).ghoul(), "not a Ghoul");
            helper.assertTrue("tensura:elf".equals(race(p)), "race is " + race(p));
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void ghoulCannotEvolve(GameTestHelper helper) {
        RecordingPlayer ghoul = RecordingPlayer.create(helper);
        RecordingPlayer control = RecordingPlayer.create(helper);
        try {
            // control: the same call goes through for a player who is not a Ghoul, so it does reach SET_RACE
            // a vampire evolving along its own line (the vampire line is for vampires since 13d, see VampirismTensuraGameTests)
            setRace(control, "tensura:human");
            helper.assertTrue(de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(control).setFactionAndLevel(de.teamlapen.vampirism.api.VReference.VAMPIRE_FACTION, 1), "could not make the control a vampire");
            helper.assertTrue(RaceAPI.getRaceFrom(control).evolveRace(ResourceLocation.parse("tensura:vampire_lord")) && "tensura:vampire_lord".equals(race(control)),
                    "the control evolution failed: " + race(control));
            helper.assertTrue(!control.received(NO_EVOLVE), "a non-Ghoul was told to finish the turning");

            setRace(ghoul, "tensura:human");
            finishSanguinare(ghoul);
            helper.assertTrue("tensura:ghoul".equals(race(ghoul)), "setup: race is " + race(ghoul));
            // RaceHelper.evolveRace answers true after the attempt whatever setRace said (its code returns true on every path
            // past the checks), so the race is what proves the refusal; ManasCore's own call answers false
            evolveTo(helper, ghoul, "tensura:elf");
            helper.assertTrue(!RaceAPI.getRaceFrom(ghoul).evolveRace(ResourceLocation.parse("tensura:elf")), "Races.evolveRace worked for a Ghoul");
            helper.assertTrue("tensura:ghoul".equals(race(ghoul)), "race is " + race(ghoul));
            helper.assertTrue(ghoul.received(NO_EVOLVE), "the player was not told why");
            // only evolutions are refused: a plain race change (a command, a cure) is not
            helper.assertTrue(RaceAPI.getRaceFrom(ghoul).setRace(ResourceLocation.parse("tensura:human"), false) && "tensura:human".equals(race(ghoul)),
                    "a plain race change was refused");
        } finally {
            reset(ghoul);
            reset(control);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void ghoulCompletesTurning(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            setRace(p, "tensura:human");
            finishSanguinare(p);
            helper.assertTrue("tensura:ghoul".equals(race(p)), "setup: race is " + race(p));
            BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().turningTicksLeft(9000).build());
            p.setItemInHand(InteractionHand.MAIN_HAND, net.ofatech.supernaturalbloodlines.parts.species.gametest.BloodTestSupport.bloodBottle(1));
            NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND));
            BloodlineState s = BloodlineAccess.get(p);
            helper.assertTrue(!s.ghoul() && !s.inTurning(), "the turning did not complete: " + s);
            helper.assertTrue("tensura:vampire".equals(race(p)), "race is " + race(p));
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == VReference.VAMPIRE_FACTION
                    && VampirismAPI.factionPlayerHandler(p).getCurrentLevel() == 1, "not a level 1 vampire");
            // evolutions work again
            helper.assertTrue(evolveTo(helper, p, "tensura:vampire_overcomer") && "tensura:vampire_overcomer".equals(race(p)), "no evolution after the turning: " + race(p));
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void elfGhoulCompletesTurningKeepingRace(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            setRace(p, "tensura:elf");
            finishSanguinare(p);
            BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().turningTicksLeft(9000).build());
            p.setItemInHand(InteractionHand.MAIN_HAND, net.ofatech.supernaturalbloodlines.parts.species.gametest.BloodTestSupport.bloodBottle(1));
            NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND));
            helper.assertTrue(!BloodlineAccess.get(p).ghoul() && "tensura:elf".equals(race(p)), "race is " + race(p) + ", state " + BloodlineAccess.get(p));
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    /** vampirism_tensura (VampireSync.raceOnCure) may be off, so species_tensura sets the race back to human itself. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void clearedGhoulOutsideTheVampiresIsHuman(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            setRace(p, "tensura:ghoul");
            // a Ghoul flag with no vampire faction behind it (what is left when the cure mapping is not there to act first)
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().ghoul(true).build());
            helper.assertTrue("tensura:ghoul".equals(race(p)), "setup: race is " + race(p));
            BloodlineAccess.set(p, BloodlineState.NONE);
            helper.assertTrue("tensura:human".equals(race(p)), "race is " + race(p));
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    private static ServerPlayer dyingWithVampireBlood(GameTestHelper helper, String raceId) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        setRace(p, raceId);
        BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().vampireBloodUntil(helper.getLevel().getGameTime() + 1000).build());
        p.hurt(helper.getLevel().damageSources().generic(), 1000f);
        RaceSettled.settle(p);
        return p;
    }

    /** The owner's playtest: a human with vampire blood died and stayed human; the turning shows the Ghoul race (R480). */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void humanWhoDiesWithVampireBloodIsTheGhoulRace(GameTestHelper helper) {
        ServerPlayer p = dyingWithVampireBlood(helper, "tensura:human");
        try {
            helper.assertTrue(BloodlineAccess.get(p).inTurning(), "not in the turning: " + BloodlineAccess.get(p));
            helper.assertTrue("tensura:ghoul".equals(race(p)), "race is " + race(p));
            // the race mapper did not take the write for a pick: no Ghoul flag, no faction
            helper.assertTrue(!BloodlineAccess.get(p).ghoul() && VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == null,
                    "the ghoul race was mapped: " + BloodlineAccess.get(p) + " " + VampirismAPI.factionPlayerHandler(p).getCurrentFaction());
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void drinkingHumanBloodInTheTurningMakesTheVampireRace(GameTestHelper helper) {
        ServerPlayer p = dyingWithVampireBlood(helper, "tensura:human");
        try {
            helper.assertTrue("tensura:ghoul".equals(race(p)), "setup: race is " + race(p));
            TurningHandler.drankHumanBlood(p);
            RaceSettled.settle(p);
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == VReference.VAMPIRE_FACTION && !BloodlineAccess.get(p).inTurning(),
                    "the turning did not complete: " + BloodlineAccess.get(p));
            helper.assertTrue("tensura:vampire".equals(race(p)), "race is " + race(p));
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aFailedTurningBringsTheOldRaceBack(GameTestHelper helper) {
        // not through the dying state: its wake holds the player, and this is about the end of the clock
        ServerPlayer p = TestPlayers.createMortal(helper);
        try {
            setRace(p, "tensura:human");
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().turningTicksLeft(20).build());
            helper.assertTrue("tensura:ghoul".equals(race(p)), "setup: race is " + race(p));
            TurningHandler.secondPassed(p);
            helper.assertTrue(p.isDeadOrDying() && !BloodlineAccess.get(p).inTurning(), "the turning did not fail: " + BloodlineAccess.get(p));
            helper.assertTrue("tensura:human".equals(race(p)), "race is " + race(p));
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aTurningThatEndsQuietlyBringsTheOldRaceBack(GameTestHelper helper) {
        ServerPlayer p = dyingWithVampireBlood(helper, "tensura:human");
        try {
            helper.assertTrue("tensura:ghoul".equals(race(p)), "setup: race is " + race(p));
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.HUNTER_FACTION, 1), "could not make a hunter");
            TurningHandler.drankHumanBlood(p);
            RaceSettled.settle(p);
            helper.assertTrue(!BloodlineAccess.get(p).inTurning() && "tensura:human".equals(race(p)), "race is " + race(p));
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void otherRacesKeepTheirRaceInTheTurning(GameTestHelper helper) {
        ServerPlayer p = dyingWithVampireBlood(helper, "tensura:elf");
        try {
            helper.assertTrue(BloodlineAccess.get(p).inTurning() && "tensura:elf".equals(race(p)), "race is " + race(p));
            TurningHandler.drankHumanBlood(p);
            RaceSettled.settle(p);
            helper.assertTrue("tensura:elf".equals(race(p)), "race is " + race(p));
        } finally {
            reset(p);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void leavingTheVampiresAsAGhoulGoesBackToHuman(GameTestHelper helper) {
        RecordingPlayer p = RecordingPlayer.create(helper);
        try {
            setRace(p, "tensura:human");
            finishSanguinare(p);
            VampirismAPI.factionPlayerHandler(p).leaveFaction(true);
            helper.assertTrue(!BloodlineAccess.get(p).ghoul() && "tensura:human".equals(race(p)), "race is " + race(p) + ", state " + BloodlineAccess.get(p));
        } finally {
            reset(p);
        }
        helper.succeed();
    }
}

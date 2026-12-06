package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.InfectionSire;
import net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperIndex;
import net.ofatech.supernaturalbloodlines.parts.species.ripper.RipperLifecycle;
import net.ofatech.supernaturalbloodlines.parts.species.turning.TurningHandler;

/** The Ripper gene (R390-R396): the roll, the sire line, waking, the feed, the diet, the reveal and the dormant data. */
@PrefixGameTestTemplate(false)
public final class RipperGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private RipperGameTests() {
    }

    static ServerPlayer vampire(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createMortal(helper);
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not make a vampire");
        return p;
    }

    static RipperState ripper(ServerPlayer p) {
        return BloodlineAccess.get(p).ripper();
    }

    static void set(ServerPlayer p, RipperState r) {
        BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().ripper(r).build());
    }

    /** Pins the roll and the chances (0.05 and 0.50), runs the body in the same tick, puts them back. */
    static void rolling(double roll, Runnable body) {
        pin(roll);
        try {
            body.run();
        } finally {
            unpin();
        }
    }

    static void pin(double roll) {
        SpeciesConfig.overrideRipperEnabled(true);
        SpeciesConfig.overrideRipperBaseChance(0.05);
        SpeciesConfig.overrideRipperSireChance(0.50); // the owner's defaults, whatever a dev Admin page says
        RipperLifecycle.useRoll(() -> roll);
    }

    /** Back to the GameTest run's own roll, which never passes (one place: {@link RipperLifecycle#neverRoll}). */
    static void unpin() {
        RipperLifecycle.resetRoll();
        SpeciesConfig.overrideRipperBaseChance(null);
        SpeciesConfig.overrideRipperSireChance(null);
        SpeciesConfig.overrideRipperEnabled(null);
    }

    /**
     * For a test that has to see the check the end of the tick makes (after a faction change or a state change): the roll is pinned until the delayed
     * assertions ran, so the test is in a batch of its own (it must not overlap another test that pins) and a failure on either side puts the roll back.
     */
    static void pinnedUntilDelay(GameTestHelper helper, double roll, int delay, Runnable now, Runnable later) {
        pin(roll);
        try {
            now.run();
        } catch (RuntimeException e) {
            unpin();
            throw e;
        }
        helper.runAfterDelay(delay, () -> {
            try {
                later.run();
            } finally {
                unpin();
            }
            helper.succeed();
        });
    }

    // ---- the roll and the sire line (Task 4) ----

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aTurnedVampireIsRolledOnceAtTheBaseChance(GameTestHelper helper) {
        ServerPlayer lucky = vampire(helper);
        ServerPlayer edge = vampire(helper);
        rolling(0.049, () -> {
            RipperLifecycle.recheck(lucky);
            helper.assertTrue(ripper(lucky).rolled() && ripper(lucky).gene(), "a roll under the chance gave no gene: " + ripper(lucky));
            RipperLifecycle.useRoll(() -> 0.99);
            RipperLifecycle.recheck(lucky);
            helper.assertTrue(ripper(lucky).gene(), "a second check rerolled the gene away");
            RipperLifecycle.useRoll(() -> 0.05);
            RipperLifecycle.recheck(edge);
            helper.assertTrue(ripper(edge).rolled() && !ripper(edge).gene(), "a roll equal to the chance gave the gene: " + ripper(edge));
        });
        helper.succeed();
    }

    /**
     * The GameTest server's own roll never passes (SpeciesPart installs {@code neverRoll}), so the other ~2900 tests' vampires are never Rippers by chance.
     * Asserted on the roll itself, not on a 5% outcome: delete the install and this fails every time.
     */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void theGameTestServersOwnRollNeverPasses(GameTestHelper helper) {
        RipperLifecycle.resetRoll();
        helper.assertTrue(RipperLifecycle.rollNow() == 1.0, "the GameTest server's unpinned roll can pass: " + RipperLifecycle.rollNow());
        helper.succeed();
    }

    /** What a test pins is what is used, not the settings: a dev Admin edit cannot change a Ripper rule test. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void thePinnedChancesAreTheOnesUsedWhateverTheSettingsSay(GameTestHelper helper) {
        ServerPlayer always = vampire(helper);
        ServerPlayer never = vampire(helper);
        try {
            SpeciesConfig.overrideRipperEnabled(true);
            RipperLifecycle.useRoll(() -> 0.99);
            SpeciesConfig.overrideRipperBaseChance(1.0);
            SpeciesConfig.overrideRipperSireChance(1.0);
            RipperLifecycle.recheck(always);
            RipperLifecycle.useRoll(() -> 0.0);
            SpeciesConfig.overrideRipperBaseChance(0.0);
            SpeciesConfig.overrideRipperSireChance(0.0);
            RipperLifecycle.recheck(never);
        } finally {
            unpin();
        }
        helper.assertTrue(ripper(always).gene(), "a pinned chance of 1.0 did not give the gene");
        helper.assertTrue(ripper(never).rolled() && !ripper(never).gene(), "a pinned chance of 0.0 gave the gene");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRipperSireRaisesTheChanceAndAnUnknownSireDoesNot(GameTestHelper helper) {
        UUID ripperSire = UUID.randomUUID();
        UUID plainSire = UUID.randomUUID();
        ServerPlayer withRipper = vampire(helper);
        ServerPlayer withPlain = vampire(helper);
        ServerPlayer withNpc = vampire(helper);
        ServerPlayer withCreature = vampire(helper);
        RipperIndex.get(helper.getLevel().getServer()).set(ripperSire, true);
        try {
            rolling(0.4, () -> {
                BloodlineAccess.set(withRipper, BloodlineAccess.get(withRipper).toBuilder().sire(ripperSire).build());
                RipperLifecycle.recheck(withRipper);
                helper.assertTrue(ripper(withRipper).gene(), "a Ripper sire (offline: only the index knows) gave no raised chance");
                BloodlineAccess.set(withPlain, BloodlineAccess.get(withPlain).toBuilder().sire(plainSire).build());
                RipperLifecycle.recheck(withPlain);
                helper.assertTrue(ripper(withPlain).rolled() && !ripper(withPlain).gene(), "a sire who is no Ripper raised the chance");
                BloodlineAccess.set(withNpc, BloodlineAccess.get(withNpc).toBuilder().sire(NpcOriginal.KLAUS.uuid()).build());
                RipperLifecycle.recheck(withNpc);
                helper.assertTrue(ripper(withNpc).rolled() && !ripper(withNpc).gene(), "an NPC Original sire raised the chance");
                BloodlineAccess.set(withCreature, BloodlineAccess.get(withCreature).toBuilder().sire(UUID.randomUUID()).build());
                RipperLifecycle.recheck(withCreature);
                helper.assertTrue(ripper(withCreature).rolled() && !ripper(withCreature).gene(), "a sire nobody knows raised the chance");
            });
        } finally {
            RipperIndex.get(helper.getLevel().getServer()).set(ripperSire, false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void originalsNeverCarryEvenWithARipperSire(GameTestHelper helper) {
        UUID ripperSire = UUID.randomUUID();
        RipperIndex.get(helper.getLevel().getServer()).set(ripperSire, true);
        try {
            rolling(0.0, () -> {
                for (Species sp : new Species[]{Species.ORIGINAL, Species.ORIGINAL_HYBRID}) {
                    ServerPlayer p = vampire(helper);
                    BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().species(sp).sire(ripperSire).build());
                    RipperLifecycle.recheck(p);
                    helper.assertTrue(ripper(p).rolled() && !ripper(p).gene(), sp + " carries it, or was never rolled: " + ripper(p));
                    helper.assertTrue(!RipperIndex.get(helper.getLevel().getServer()).has(p.getUUID()), sp + " is in the index");
                }
            });
        } finally {
            RipperIndex.get(helper.getLevel().getServer()).set(ripperSire, false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyCarrierKindIsRolled(GameTestHelper helper) {
        rolling(0.0, () -> {
            java.util.List<Species> kinds = new java.util.ArrayList<>(java.util.List.of(Species.AUGUSTINE, Species.HERETIC));
            if (ModList.get().isLoaded("werewolves")) {
                kinds.add(Species.HYBRID);
                kinds.add(Species.TRIBRID);
            }
            for (Species sp : kinds) {
                ServerPlayer p = vampire(helper);
                BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().species(sp).build());
                RipperLifecycle.recheck(p);
                helper.assertTrue(ripper(p).gene(), sp + " was not rolled in: " + ripper(p));
            }
            ServerPlayer witch = vampire(helper);
            BloodlineAccess.set(witch, BloodlineAccess.get(witch).toBuilder().species(Species.WITCH).build());
            RipperLifecycle.recheck(witch);
            helper.assertTrue(ripper(witch).rolled() && !ripper(witch).awake() && !RipperIndex.get(helper.getLevel().getServer()).has(witch.getUUID()),
                    "a witch's gene is not dormant: " + ripper(witch));
        });
        helper.succeed();
    }

    /** R474: everyone is rolled once, whatever they are; the gene is dormant (not awake, not in the sire index) in anyone who cannot carry it. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void everyPlayerIsRolledOnceAndTheGeneIsDormantInANonCarrier(GameTestHelper helper) {
        ServerPlayer human = TestPlayers.createMortal(helper);
        ServerPlayer witch = TestPlayers.createMortal(helper);
        BloodlineAccess.set(witch, BloodlineAccess.get(witch).toBuilder().species(Species.WITCH).build());
        ServerPlayer unlucky = TestPlayers.createMortal(helper);
        rolling(0.0, () -> {
            for (ServerPlayer p : java.util.List.of(human, witch)) {
                helper.assertTrue(!ripper(p).rolled(), "rolled before anything touched it");
                RipperLifecycle.recheck(p);
                helper.assertTrue(ripper(p).rolled() && ripper(p).gene() && !ripper(p).awake(), "not rolled, or woke: " + ripper(p));
                helper.assertTrue(!RipperIndex.get(helper.getLevel().getServer()).has(p.getUUID()), "a human's dormant gene is passed on through the index");
            }
            RipperLifecycle.useRoll(() -> 0.99);
            RipperLifecycle.recheck(human);
            helper.assertTrue(ripper(human).gene(), "a second check rolled again");
            RipperLifecycle.recheck(unlucky);
            helper.assertTrue(ripper(unlucky).rolled() && !ripper(unlucky).gene(), "a high roll gave the gene: " + ripper(unlucky));
        });
        helper.succeed();
    }

    /** R474: a human who missed the base roll and is turned by a Ripper sire gets the sire's higher chance once, at the turning, and never a lower one. */
    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHumanTurnedByARipperSireIsRolledAgainOnlyUpward(GameTestHelper helper) {
        UUID ripperSire = UUID.randomUUID();
        RipperIndex.get(helper.getLevel().getServer()).set(ripperSire, true);
        ServerPlayer p = TestPlayers.createMortal(helper);
        ServerPlayer withBetterBase = TestPlayers.createMortal(helper);
        try {
            rolling(0.4, () -> {
                BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().sire(ripperSire).build());
                RipperLifecycle.recheck(p);
                helper.assertTrue(ripper(p).rolled() && !ripper(p).gene() && !ripper(p).sireRolled(), "a human was not rolled at the base chance alone: " + ripper(p));
                helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not turn");
                RipperLifecycle.recheck(p);
                helper.assertTrue(ripper(p).gene() && ripper(p).sireRolled(), "the sire's chance was not used at the turning: " + ripper(p));
                SpeciesConfig.overrideRipperBaseChance(0.8);
                BloodlineAccess.set(withBetterBase, BloodlineAccess.get(withBetterBase).toBuilder().sire(ripperSire).build());
                RipperLifecycle.useRoll(() -> 0.9);
                RipperLifecycle.recheck(withBetterBase);
                helper.assertTrue(VampirismAPI.factionPlayerHandler(withBetterBase).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not turn");
                RipperLifecycle.recheck(withBetterBase);
                helper.assertTrue(!ripper(withBetterBase).gene(), "a Ripper sire lowered a higher base chance: " + ripper(withBetterBase));
            });
        } finally {
            RipperIndex.get(helper.getLevel().getServer()).set(ripperSire, false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS, batch = "ripper_pinned_turning")
    public static void aGhoulIsNotRolledUntilTheTurningIsDoneAndTheSireTheTurningWroteCounts(GameTestHelper helper) {
        UUID ripperSire = UUID.randomUUID();
        RipperIndex.get(helper.getLevel().getServer()).set(ripperSire, true);
        ServerPlayer p = vampire(helper);
        pinnedUntilDelay(helper, 0.4, 3, () -> {
            BloodlineAccess.set(p, BloodlineState.NONE.toBuilder().ghoul(true).turningTicksLeft(1000).pendingSire(ripperSire).build());
            RipperLifecycle.recheck(p);
            helper.assertTrue(ripper(p).rolled() && !ripper(p).gene() && !ripper(p).sireRolled(), "a Ghoul in the turning had more than the base roll: " + ripper(p));
            TurningHandler.drankHumanBlood(p);
        }, () -> {
            try {
                helper.assertTrue(!BloodlineAccess.get(p).ghoul() && ripperSire.equals(BloodlineAccess.get(p).sire()), "the turning did not complete: " + BloodlineAccess.get(p));
                helper.assertTrue(ripper(p).rolled() && ripper(p).gene(), "the finished turning did not roll with the sire it wrote: " + ripper(p));
            } finally {
                RipperIndex.get(helper.getLevel().getServer()).set(ripperSire, false);
            }
        });
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aCureKeepsTheGeneAndTheNextTurningDoesNotRerollIt(GameTestHelper helper) {
        ServerPlayer p = vampire(helper);
        rolling(0.0, () -> {
            BloodlineAccess.set(p, BloodlineAccess.get(p).toBuilder().ripper(new RipperState(true, true, true, true, 55)).build());
            RipperLifecycle.recheck(p);
            helper.assertTrue(RipperIndex.get(helper.getLevel().getServer()).has(p.getUUID()), "a carrier with the gene is not in the index");
            VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(null, 0);
            RipperLifecycle.recheck(p);
            helper.assertTrue(ripper(p).equals(new RipperState(true, true, false, true, 0)), "the cure did not put it to sleep: " + ripper(p));
            helper.assertTrue(!RipperIndex.get(helper.getLevel().getServer()).has(p.getUUID()), "a cured player is still in the index");
            RipperLifecycle.useRoll(() -> 0.99);
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not turn again");
            RipperLifecycle.recheck(p);
            helper.assertTrue(ripper(p).gene() && ripper(p).rolled() && !ripper(p).awake(), "the second turning rerolled or woke it: " + ripper(p));
        });
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRipperIsNeverRolledWhileTheSettingIsOffAndNothingIsLost(GameTestHelper helper) {
        ServerPlayer fresh = vampire(helper);
        ServerPlayer old = vampire(helper);
        rolling(0.0, () -> {
            SpeciesConfig.overrideRipperEnabled(false);
            RipperLifecycle.recheck(fresh);
            helper.assertTrue(!ripper(fresh).rolled(), "rolled with the setting off");
            RipperState held = new RipperState(true, true, true, true, 77);
            BloodlineAccess.set(old, BloodlineAccess.get(old).toBuilder().ripper(held).build());
            VampirismAPI.factionPlayerHandler(old).setFactionAndLevel(null, 0);
            RipperLifecycle.recheck(old);
            helper.assertTrue(ripper(old).equals(held), "the setting off still changed saved data: " + ripper(old));
            SpeciesConfig.overrideRipperEnabled(true);
            RipperLifecycle.recheck(fresh);
            helper.assertTrue(ripper(fresh).gene(), "switching it back on did not roll");
        });
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS, batch = "ripper_pinned_infection")
    public static void aSireWrittenInTheSameFactionEventIsSeen(GameTestHelper helper) {
        UUID ripperSire = UUID.randomUUID();
        RipperIndex.get(helper.getLevel().getServer()).set(ripperSire, true);
        ServerPlayer p = TestPlayers.createMortal(helper);
        pinnedUntilDelay(helper, 0.4, 3, () -> {
            p.setData(SpeciesRegistries.INFECTION_SIRE, new InfectionSire(ripperSire, "sire", helper.getLevel().getGameTime() + InfectionSire.WINDOW));
            helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1), "could not join");
        }, () -> {
            try {
                helper.assertTrue(ripperSire.equals(BloodlineAccess.get(p).sire()), "the infection sire was not written: " + BloodlineAccess.get(p).sire());
                helper.assertTrue(ripper(p).rolled() && ripper(p).gene(), "the roll did not use the sire written in the same faction event: " + ripper(p));
            } finally {
                RipperIndex.get(helper.getLevel().getServer()).set(ripperSire, false);
            }
        });
    }
}

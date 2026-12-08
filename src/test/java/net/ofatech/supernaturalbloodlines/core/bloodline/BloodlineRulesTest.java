package net.ofatech.supernaturalbloodlines.core.bloodline;

import net.ofatech.supernaturalbloodlines.core.bloodline.Outcome.Action;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent.*;
import static org.junit.jupiter.api.Assertions.*;

class BloodlineRulesTest {
    private static final UUID U = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final String REFUSAL = "supernaturalbloodlines.refusal.";

    private static BloodlineContext ctx() {
        return BloodlineContext.defaults();
    }

    private static BloodlineState st(Species species) {
        return BloodlineState.NONE.toBuilder().species(species).build();
    }

    private static BloodlineState gene(BloodlineState s) {
        return s.toBuilder().wolf(s.wolf().toBuilder().geneRolled(true).latentGene(true).build()).build();
    }

    private static Outcome run(BloodlineState s, BloodlineEvent e, BloodlineContext c) {
        return BloodlineRules.apply(s, e, c);
    }

    private static void assertRefused(Outcome o, BloodlineState unchanged, String reason) {
        assertTrue(o.refused());
        assertEquals(REFUSAL + reason, o.refusalKey());
        assertEquals(unchanged, o.state());
        assertTrue(o.actions().isEmpty());
    }

    private static void assertNoChange(Outcome o, BloodlineState s) {
        assertFalse(o.refused());
        assertEquals(s, o.state());
        assertTrue(o.actions().isEmpty());
    }

    // ---- Ghouls and the turning (plan 11) ----

    private static BloodlineState ghoul() {
        return BloodlineState.NONE.toBuilder().ghoul(true).build();
    }

    private static BloodlineState turning() {
        return BloodlineState.NONE.toBuilder().turningTicksLeft(24000).build();
    }

    @Test
    void sanguinareFinishedMakesGhoul() {
        Outcome o = run(BloodlineState.NONE, SANGUINARE_FINISHED, ctx());
        assertFalse(o.refused());
        assertTrue(o.state().ghoul());
        assertEquals(Species.NONE, o.state().species());
        assertTrue(o.actions().isEmpty());
    }

    @Test
    void sanguinareFinishedChangesNothingForAVampireSpeciesOrAnExistingFaction() {
        for (Species sp : new Species[] {Species.ORIGINAL, Species.ORIGINAL_HYBRID, Species.HYBRID, Species.TRIBRID, Species.HERETIC}) {
            assertNoChange(run(st(sp), SANGUINARE_FINISHED, ctx()), st(sp));
        }
        // an existing vampire (faction already joined) is never made a ghoul
        assertNoChange(run(BloodlineState.NONE, SANGUINARE_FINISHED, ctx().withFaction(BaseFaction.VAMPIRE)), BloodlineState.NONE);
        assertNoChange(run(BloodlineState.NONE, SANGUINARE_FINISHED, ctx().withFaction(BaseFaction.WEREWOLF)), BloodlineState.NONE);
        assertNoChange(run(ghoul(), SANGUINARE_FINISHED, ctx().withFaction(BaseFaction.VAMPIRE)), ghoul());
    }

    @Test
    void witchAndSiphonerBecomeGhoulsToo() {
        assertTrue(run(st(Species.WITCH), SANGUINARE_FINISHED, ctx()).state().ghoul());
        assertTrue(run(st(Species.SIPHONER), SANGUINARE_FINISHED, ctx()).state().ghoul());
    }

    @Test
    void drankVampireBloodSetsExpiry() {
        Outcome o = run(BloodlineState.NONE, DRANK_VAMPIRE_BLOOD, ctx().withGameTime(100).withVampireBloodTicks(500));
        assertEquals(600, o.state().vampireBloodUntil());
        // drinking again renews it
        assertEquals(900, run(o.state(), DRANK_VAMPIRE_BLOOD, ctx().withGameTime(400).withVampireBloodTicks(500)).state().vampireBloodUntil());
    }

    @Test
    void drankVampireBloodDoesNothingForThoseWhoCannotTurn() {
        assertNoChange(run(BloodlineState.NONE, DRANK_VAMPIRE_BLOOD, ctx().withFaction(BaseFaction.VAMPIRE)), BloodlineState.NONE);
        assertNoChange(run(BloodlineState.NONE, DRANK_VAMPIRE_BLOOD, ctx().withFaction(BaseFaction.WEREWOLF)), BloodlineState.NONE);
        assertNoChange(run(BloodlineState.NONE, DRANK_VAMPIRE_BLOOD, ctx().withFaction(BaseFaction.HUNTER)), BloodlineState.NONE);
        // a ghoul is in the faction and can still turn
        assertEquals(24000, run(ghoul(), DRANK_VAMPIRE_BLOOD, ctx().withFaction(BaseFaction.VAMPIRE)).state().vampireBloodUntil());
    }

    @Test
    void anOriginalsBloodInThemIsThePendingSireOfTheTurningAndNothingElseIsSired() {
        BloodlineState marked = BloodlineState.NONE.toBuilder().vampireBloodUntil(1000).build();
        BloodlineState started = run(marked, DIED_WITH_VAMPIRE_BLOOD, ctx().withGameTime(5).withBloodSource(U)).state();
        assertEquals(U, started.pendingSire());
        assertNull(started.sire(), "dying with the blood does not sire yet");
        assertNull(run(marked, DIED_WITH_VAMPIRE_BLOOD, ctx().withGameTime(5)).state().pendingSire());
        // completing the turning makes the pending sire the sire, and clears it
        Outcome done = run(started, TURNING_FED, ctx());
        assertEquals(U, done.state().sire());
        assertNull(done.state().pendingSire());
        assertTrue(done.actions().contains(Action.JOIN_VAMPIRE));
        // a Ghoul that finishes turning gets it too
        assertEquals(U, run(started.toBuilder().ghoul(true).build(), TURNING_FED, ctx().withFaction(BaseFaction.VAMPIRE)).state().sire());
    }

    @Test
    void leavingTheVampiresDropsThePendingSire() {
        BloodlineState started = turning().toBuilder().pendingSire(U).build();
        assertNull(run(started, LEFT_BASE_FACTION, ctx().withFaction(BaseFaction.VAMPIRE)).state().pendingSire());
    }

    @Test
    void theFirstSireWinsAndAFailedOrQuietTurningSiresNobody() {
        UUID other = UUID.fromString("00000000-0000-0000-0000-0000000000b2");
        BloodlineState started = turning().toBuilder().pendingSire(U).build();
        assertEquals(other, run(started.toBuilder().sire(other).build(), TURNING_FED, ctx()).state().sire());
        assertEquals(U, run(started.toBuilder().sire(other).severedSire(other).build(), TURNING_FED, ctx()).state().sire(), "a severed sire is replaced");
        Outcome failed = run(started, TURNING_FAILED, ctx());
        assertNull(failed.state().sire());
        assertNull(failed.state().pendingSire());
        Outcome quiet = run(started, TURNING_FED, ctx().withFaction(BaseFaction.HUNTER));
        assertNull(quiet.state().sire());
        assertNull(quiet.state().pendingSire());
    }

    @Test
    void diedWithVampireBloodStartsTurning() {
        BloodlineState marked = BloodlineState.NONE.toBuilder().vampireBloodUntil(1000).build();
        Outcome o = run(marked, DIED_WITH_VAMPIRE_BLOOD, ctx().withGameTime(999).withTransitionTicks(7777));
        assertFalse(o.refused());
        assertEquals(7777, o.state().turningTicksLeft());
        assertTrue(o.state().inTurning());
        assertEquals(0, o.state().vampireBloodUntil());
        assertFalse(o.state().inTransition());
        assertTrue(o.actions().isEmpty());
        // a ghoul turns the same way
        assertTrue(run(marked.toBuilder().ghoul(true).build(), DIED_WITH_VAMPIRE_BLOOD,
                ctx().withFaction(BaseFaction.VAMPIRE).withGameTime(5)).state().inTurning());
    }

    @Test
    void expiredVampireBloodNoTransition() {
        BloodlineState marked = BloodlineState.NONE.toBuilder().vampireBloodUntil(1000).build();
        assertNoChange(run(marked, DIED_WITH_VAMPIRE_BLOOD, ctx().withGameTime(1000)), marked);
        assertNoChange(run(marked, DIED_WITH_VAMPIRE_BLOOD, ctx().withGameTime(5000)), marked);
        assertNoChange(run(BloodlineState.NONE, DIED_WITH_VAMPIRE_BLOOD, ctx()), BloodlineState.NONE);
    }

    @Test
    void vampireBloodDuringHybridTransitionIgnored() {
        BloodlineState s = BloodlineState.NONE.toBuilder().vampireBloodUntil(1000).inTransition(true).transitionTicksLeft(500).build();
        assertNoChange(run(s, DIED_WITH_VAMPIRE_BLOOD, ctx().withFaction(BaseFaction.WEREWOLF).withGameTime(1)), s);
        assertNoChange(run(s, DIED_WITH_VAMPIRE_BLOOD, ctx().withGameTime(1)), s);
    }

    @Test
    void diedWithVampireBloodOnlyStartsOneTurning() {
        BloodlineState s = turning().toBuilder().turningTicksLeft(300).vampireBloodUntil(1000).build();
        assertNoChange(run(s, DIED_WITH_VAMPIRE_BLOOD, ctx().withGameTime(1)), s);
    }

    @Test
    void diedWithVampireBloodDoesNothingForVampiresWerewolvesAndHunters() {
        BloodlineState marked = BloodlineState.NONE.toBuilder().vampireBloodUntil(1000).build();
        for (BaseFaction f : new BaseFaction[] {BaseFaction.VAMPIRE, BaseFaction.WEREWOLF, BaseFaction.HUNTER}) {
            assertNoChange(run(marked, DIED_WITH_VAMPIRE_BLOOD, ctx().withFaction(f).withGameTime(1)), marked);
        }
    }

    @Test
    void turningFedCompletes() {
        BloodlineState s = turning();
        Outcome o = run(s, TURNING_FED, ctx());
        assertFalse(o.refused());
        assertEquals(0, o.state().turningTicksLeft());
        assertFalse(o.state().ghoul());
        assertEquals(List.of(Action.JOIN_VAMPIRE), o.actions());
    }

    @Test
    void turningFedClearsAGhoulWithoutAJoin() {
        BloodlineState s = turning().toBuilder().ghoul(true).build();
        Outcome o = run(s, TURNING_FED, ctx().withFaction(BaseFaction.VAMPIRE));
        assertFalse(o.state().ghoul());
        assertFalse(o.state().inTurning());
        assertTrue(o.actions().isEmpty());
    }

    @Test
    void turningFedEndsQuietlyForSomeoneWhoCanNoLongerTurn() {
        for (BaseFaction f : new BaseFaction[] {BaseFaction.HUNTER, BaseFaction.WEREWOLF}) {
            Outcome o = run(turning(), TURNING_FED, ctx().withFaction(f));
            assertFalse(o.refused());
            assertEquals(BloodlineState.NONE, o.state());
            assertTrue(o.actions().isEmpty(), "a " + f + " was switched into the vampires");
        }
        // a vampire who is not a Ghoul too
        Outcome vamp = run(turning(), TURNING_FED, ctx().withFaction(BaseFaction.VAMPIRE));
        assertEquals(BloodlineState.NONE, vamp.state());
        assertTrue(vamp.actions().isEmpty());
    }

    @Test
    void turningFailedKillsNobodyWhoCanNoLongerTurn() {
        for (BaseFaction f : new BaseFaction[] {BaseFaction.HUNTER, BaseFaction.WEREWOLF, BaseFaction.VAMPIRE}) {
            Outcome o = run(turning(), TURNING_FAILED, ctx().withFaction(f));
            assertEquals(BloodlineState.NONE, o.state());
            assertTrue(o.actions().isEmpty(), "a " + f + " was killed by a turning that no longer applied");
        }
    }

    @Test
    void leavingTheVampiresEndsTheGhoulAndTheTurning() {
        BloodlineState mid = ghoul().toBuilder().turningTicksLeft(5000).vampireBloodUntil(900).build();
        for (BloodlineEvent e : new BloodlineEvent[] {LEFT_BASE_FACTION, RITE_OF_CLEANSING_BLOOD, DRANK_THE_CURE}) {
            BloodlineState after = run(mid, e, ctx().withFaction(BaseFaction.VAMPIRE)).state();
            assertFalse(after.ghoul(), e + " left the Ghoul flag");
            assertEquals(0, after.turningTicksLeft(), e + " left the turning running");
            assertEquals(0, after.vampireBloodUntil(), e + " left vampire blood");
        }
        // a plain vampire is unchanged by leaving
        assertNoChange(run(BloodlineState.NONE, LEFT_BASE_FACTION, ctx().withFaction(BaseFaction.VAMPIRE)), BloodlineState.NONE);
    }

    @Test
    void turningFedOutsideTheTurningDoesNothing() {
        assertNoChange(run(BloodlineState.NONE, TURNING_FED, ctx()), BloodlineState.NONE);
        assertNoChange(run(ghoul(), TURNING_FED, ctx().withFaction(BaseFaction.VAMPIRE)), ghoul());
    }

    @Test
    void turningFailedEnds() {
        Outcome o = run(turning().toBuilder().ghoul(true).build(), TURNING_FAILED, ctx().withFaction(BaseFaction.VAMPIRE));
        assertEquals(0, o.state().turningTicksLeft());
        assertTrue(o.state().ghoul()); // a ghoul stays a ghoul
        assertEquals(List.of(Action.KILL_PLAYER), o.actions());
        assertFalse(run(turning(), TURNING_FAILED, ctx()).state().ghoul());
    }

    @Test
    void turningFailedOutsideTheTurningDoesNothing() {
        assertNoChange(run(BloodlineState.NONE, TURNING_FAILED, ctx()), BloodlineState.NONE);
    }

    @Test
    void gaveUpEndsTheTurningAndKillsNobody() {
        BloodlineState marked = turning().toBuilder().pendingSire(U).vampireBloodUntil(99).build();
        Outcome o = run(marked, TURNING_GAVE_UP, ctx());
        assertEquals(0, o.state().turningTicksLeft());
        assertEquals(0, o.state().vampireBloodUntil());
        assertNull(o.state().pendingSire());
        assertEquals(List.of(), o.actions(), "the death is the player's own, done by the caller");
        assertFalse(o.refused());
    }

    @Test
    void vampireBloodInTheTurningDoesNothing() {
        BloodlineState running = turning();
        assertNoChange(run(running, DRANK_VAMPIRE_BLOOD, ctx().withGameTime(5)), running);
        BloodlineState ghoul = turning().toBuilder().ghoul(true).build();
        assertNoChange(run(ghoul, DRANK_VAMPIRE_BLOOD, ctx().withGameTime(5).withFaction(BaseFaction.VAMPIRE)), ghoul);
        // and outside the turning it still marks
        assertEquals(5 + ctx().vampireBloodTicks(), run(BloodlineState.NONE, DRANK_VAMPIRE_BLOOD, ctx().withGameTime(5)).state().vampireBloodUntil());
    }

    @Test
    void gaveUpOutsideTheTurningChangesNothing() {
        assertNoChange(run(BloodlineState.NONE, TURNING_GAVE_UP, ctx()), BloodlineState.NONE);
        BloodlineState marked = BloodlineState.NONE.toBuilder().vampireBloodUntil(99).build();
        assertNoChange(run(marked, TURNING_GAVE_UP, ctx()), marked);
    }

    @Test
    void gaveUpKeepsAGhoulAGhoulAndTheSire() {
        BloodlineState ghoul = turning().toBuilder().ghoul(true).sire(U).build();
        Outcome o = run(ghoul, TURNING_GAVE_UP, ctx().withFaction(BaseFaction.VAMPIRE));
        assertTrue(o.state().ghoul());
        assertEquals(U, o.state().sire());
        assertEquals(0, o.state().turningTicksLeft());
    }

    // ---- Immortality ----

    @Test
    void immortalityMakesOriginal() {
        Outcome o = run(BloodlineState.NONE, RITE_OF_IMMORTALITY, ctx());
        assertFalse(o.refused());
        assertEquals(Species.ORIGINAL, o.state().species());
        assertEquals(List.of(Action.JOIN_VAMPIRE), o.actions());
    }

    @Test
    void refusalImmortalityNotHumanLike() {
        assertRefused(run(BloodlineState.NONE, RITE_OF_IMMORTALITY, ctx().withHumanLike(false)), BloodlineState.NONE, "not_human_like");
    }

    @Test
    void refusalImmortalityHasFaction() {
        assertRefused(run(BloodlineState.NONE, RITE_OF_IMMORTALITY, ctx().withFaction(BaseFaction.WEREWOLF)), BloodlineState.NONE, "has_faction");
    }

    @Test
    void refusalImmortalityCapReached() {
        assertRefused(run(BloodlineState.NONE, RITE_OF_IMMORTALITY, ctx().withMaxOriginals(1).withOriginalsInWorld(1)), BloodlineState.NONE, "original_cap");
    }

    @Test
    void immortalityBelowCapIsAllowed() {
        assertEquals(Species.ORIGINAL, run(BloodlineState.NONE, RITE_OF_IMMORTALITY, ctx().withMaxOriginals(2).withOriginalsInWorld(1)).state().species());
    }

    @Test
    void refusalImmortalityAlreadyHasSpecies() {
        BloodlineState witch = st(Species.WITCH);
        assertRefused(run(witch, RITE_OF_IMMORTALITY, ctx()), witch, "has_species");
    }

    @Test
    void refusalImmortalityCarriesTheVampireLineageGene() {
        BloodlineState carrier = BloodlineState.NONE.toBuilder().magic(new MagicGenes(false, false, true, true)).build();
        assertRefused(run(carrier, RITE_OF_IMMORTALITY, ctx()), carrier, "has_vampire_lineage");
        BloodlineState witchGene = BloodlineState.NONE.toBuilder().magic(new MagicGenes(true, false, false, true)).build();
        assertEquals(Species.ORIGINAL, run(witchGene, RITE_OF_IMMORTALITY, ctx()).state().species(), "only the lineage gene blocks it");
    }

    // ---- Hybrid transition ----

    @Test
    void werewolfDiesWithOriginalBloodStartsTransition() {
        Outcome o = run(BloodlineState.NONE, DIED_WITH_ORIGINAL_BLOOD, ctx().withFaction(BaseFaction.WEREWOLF).withBloodSource(U));
        assertTrue(o.state().inTransition());
        assertEquals(24000, o.state().transitionTicksLeft());
        assertEquals(U, o.state().pendingSire());
        assertEquals(Species.NONE, o.state().species());
    }

    @Test
    void nonWerewolfDyingWithOriginalBloodIsUnaffected() {
        assertNoChange(run(BloodlineState.NONE, DIED_WITH_ORIGINAL_BLOOD, ctx().withBloodSource(U)), BloodlineState.NONE);
    }

    @Test
    void siphonerCannotStartHybridTransition() {
        BloodlineState s = st(Species.SIPHONER);
        assertRefused(run(s, DIED_WITH_ORIGINAL_BLOOD, ctx().withFaction(BaseFaction.WEREWOLF).withBloodSource(U)), s, "siphoner_hybrid");
    }

    @Test
    void doppelgangerBloodCompletesHybrid() {
        BloodlineState s = BloodlineState.NONE.toBuilder().inTransition(true).transitionTicksLeft(100).pendingSire(U).build();
        Outcome o = run(s, DRANK_DOPPELGANGER_BLOOD, ctx().withGameTime(900));
        assertEquals(Species.HYBRID, o.state().species());
        assertEquals(U, o.state().sire());
        assertFalse(o.state().inTransition());
        assertNull(o.state().pendingSire());
        assertEquals(0, o.state().transitionTicksLeft());
        assertFalse(o.state().hybridCurseBound());
        assertEquals(900, o.state().turnedAt());
    }

    @Test
    void witchCompletingTransitionBecomesTribrid() {
        BloodlineState s = st(Species.WITCH).toBuilder().witchLayer(true).inTransition(true).pendingSire(U).build();
        Outcome o = run(s, DRANK_DOPPELGANGER_BLOOD, ctx());
        assertEquals(Species.TRIBRID, o.state().species());
        assertTrue(o.state().witchLayer());
        assertEquals(U, o.state().sire());
    }

    @Test
    void doppelgangerBloodOutsideTransitionDoesNothing() {
        assertNoChange(run(BloodlineState.NONE, DRANK_DOPPELGANGER_BLOOD, ctx()), BloodlineState.NONE);
    }

    @Test
    void doppelgangerBloodCannotRescueUnstable() {
        BloodlineState s = BloodlineState.NONE.toBuilder().inTransition(true).unstable(true).pendingSire(U).build();
        assertNoChange(run(s, DRANK_DOPPELGANGER_BLOOD, ctx()), s);
    }

    // ---- Without Werewolves ----

    @Test
    void hybridTypesAreRefusedWithoutWerewolves() {
        BloodlineContext noWolves = ctx().withWerewolvesLoaded(false);
        BloodlineState moonReady = gene(st(Species.ORIGINAL));
        assertRefused(run(moonReady, RITE_OF_THE_MOON, noWolves), moonReady, "needs_werewolves");
        assertRefused(run(st(Species.ORIGINAL), RITE_OF_LINEAGE_AWAKEN, noWolves), st(Species.ORIGINAL), "needs_werewolves");
        BloodlineState inTransition = BloodlineState.NONE.toBuilder().inTransition(true).pendingSire(U).build();
        assertRefused(run(inTransition, DRANK_DOPPELGANGER_BLOOD, noWolves), inTransition, "needs_werewolves");
        assertRefused(run(BloodlineState.NONE, DIED_WITH_ORIGINAL_BLOOD, noWolves.withFaction(BaseFaction.WEREWOLF).withBloodSource(U)),
                BloodlineState.NONE, "needs_werewolves");
    }

    @Test
    void werewolvesAreNotNeededForTheRestOfTheSpecies() {
        BloodlineContext noWolves = ctx().withWerewolvesLoaded(false);
        assertEquals(Species.ORIGINAL, run(BloodlineState.NONE, RITE_OF_IMMORTALITY, noWolves).state().species());
        assertEquals(Species.WITCH, run(BloodlineState.NONE, ANCESTRAL_CALLING_WITCH, noWolves).state().species());
        assertEquals(Species.HERETIC, run(st(Species.SIPHONER), JOINED_VAMPIRE, noWolves).state().species());
        // leaving a hybrid type is always allowed
        assertEquals(Species.NONE, run(st(Species.HYBRID), RITE_OF_CLEANSING_BLOOD, noWolves).state().species());
    }

    @Test
    void otherBloodMakesUnstable() {
        BloodlineState s = BloodlineState.NONE.toBuilder().inTransition(true).pendingSire(U).build();
        Outcome o = run(s, DRANK_OTHER_BLOOD, ctx());
        assertTrue(o.state().unstable());
        assertTrue(o.state().inTransition());
    }

    @Test
    void otherBloodOutsideTransitionDoesNothing() {
        assertNoChange(run(BloodlineState.NONE, DRANK_OTHER_BLOOD, ctx()), BloodlineState.NONE);
    }

    @Test
    void unstableDeathRevertsToWerewolf() {
        BloodlineState s = st(Species.WITCH).toBuilder().witchLayer(true).inTransition(true).unstable(true)
                .transitionTicksLeft(5).pendingSire(U).build();
        Outcome o = run(s, UNSTABLE_DEATH, ctx());
        assertEquals(Species.WITCH, o.state().species());
        assertTrue(o.state().witchLayer());
        assertFalse(o.state().inTransition());
        assertFalse(o.state().unstable());
        assertNull(o.state().pendingSire());
        assertEquals(0, o.state().transitionTicksLeft());
        assertNull(o.state().sire());
    }

    @Test
    void timeoutKillsAndReverts() {
        BloodlineState s = BloodlineState.NONE.toBuilder().inTransition(true).pendingSire(U).build();
        Outcome o = run(s, TRANSITION_TIMEOUT, ctx());
        assertEquals(List.of(Action.KILL_PLAYER), o.actions());
        assertFalse(o.state().inTransition());
        assertNull(o.state().pendingSire());
        assertEquals(Species.NONE, o.state().species());
    }

    @Test
    void timeoutOutsideTransitionDoesNothing() {
        assertNoChange(run(BloodlineState.NONE, TRANSITION_TIMEOUT, ctx()), BloodlineState.NONE);
    }

    // ---- Joining vampires ----

    @Test
    void witchJoiningVampireLosesMagic() {
        BloodlineState s = st(Species.WITCH).toBuilder().witchLayer(true).build();
        Outcome o = run(s, JOINED_VAMPIRE, ctx());
        assertEquals(Species.NONE, o.state().species());
        assertFalse(o.state().witchLayer());
    }

    @Test
    void siphonerJoiningVampireBecomesHeretic() {
        assertEquals(Species.HERETIC, run(st(Species.SIPHONER), JOINED_VAMPIRE, ctx()).state().species());
    }

    @Test
    void plainHumanJoiningVampireKeepsNoSpecies() {
        assertNoChange(run(BloodlineState.NONE, JOINED_VAMPIRE, ctx()), BloodlineState.NONE);
    }

    // ---- Rite of the Moon / lineage / gene ----

    @Test
    void originalRiteOfMoonNeedsGene() {
        Outcome o = run(gene(st(Species.ORIGINAL)), RITE_OF_THE_MOON, ctx());
        assertEquals(Species.ORIGINAL_HYBRID, o.state().species());
        assertFalse(o.state().hybridCurseBound());
        assertEquals(List.of(Action.LEAVE_FACTION, Action.JOIN_WEREWOLF), o.actions());
        assertRefused(run(st(Species.ORIGINAL), RITE_OF_THE_MOON, ctx()), st(Species.ORIGINAL), "no_gene");
    }

    @Test
    void moonRiteOnOriginalMakesTheWolfLayerBornOmega() {
        WolfState w = run(gene(st(Species.ORIGINAL)), RITE_OF_THE_MOON, ctx()).state().wolf();
        assertEquals(WolfState.Lineage.BORN, w.lineage());
        assertEquals(WolfState.Rank.OMEGA, w.rank());
        assertTrue(w.latentGene());
    }

    @Test
    void moonRiteOnOriginalKeepsAnExistingLineage() {
        WolfState existing = WolfState.NONE.toBuilder().lineage(WolfState.Lineage.BITTEN).rank(WolfState.Rank.BETA)
                .geneRolled(true).latentGene(true).build();
        WolfState w = run(st(Species.ORIGINAL).toBuilder().wolf(existing).build(), RITE_OF_THE_MOON, ctx()).state().wolf();
        assertEquals(existing, w);
    }

    @Test
    void lineageAwakenOnOriginalMakesBoundOriginalHybrid() {
        Outcome o = run(st(Species.ORIGINAL), RITE_OF_LINEAGE_AWAKEN, ctx().withFaction(BaseFaction.VAMPIRE));
        assertEquals(Species.ORIGINAL_HYBRID, o.state().species());
        assertTrue(o.state().hybridCurseBound());
        assertEquals(List.of(Action.LEAVE_FACTION, Action.JOIN_WEREWOLF), o.actions());
    }

    @Test
    void lineageAwakenOnPlainVampireMakesBoundHybrid() {
        BloodlineState s = BloodlineState.NONE.toBuilder().sire(U).build();
        Outcome o = run(s, RITE_OF_LINEAGE_AWAKEN, ctx().withFaction(BaseFaction.VAMPIRE));
        assertEquals(Species.HYBRID, o.state().species());
        assertTrue(o.state().hybridCurseBound());
        assertEquals(U, o.state().sire());
        assertEquals(List.of(Action.LEAVE_FACTION, Action.JOIN_WEREWOLF), o.actions());
    }

    @Test
    void lineageAwakenWithoutFactionChangesNoSpecies() {
        assertNoChange(run(BloodlineState.NONE, RITE_OF_LINEAGE_AWAKEN, ctx()), BloodlineState.NONE);
    }

    @Test
    void vampireGeneAwakensBoundHybrid() {
        BloodlineState s = gene(BloodlineState.NONE.toBuilder().sire(U).build());
        Outcome o = run(s, GENE_AWAKENED_AS_VAMPIRE, ctx().withFaction(BaseFaction.VAMPIRE).withGameTime(77));
        assertEquals(Species.HYBRID, o.state().species());
        assertTrue(o.state().hybridCurseBound());
        assertEquals(U, o.state().sire());
        assertEquals(77, o.state().turnedAt());
        assertEquals(List.of(Action.LEAVE_FACTION, Action.JOIN_WEREWOLF), o.actions());
    }

    @Test
    void originalGeneAwakensBoundOriginalHybrid() {
        Outcome o = run(gene(st(Species.ORIGINAL)), GENE_AWAKENED_AS_VAMPIRE, ctx().withFaction(BaseFaction.VAMPIRE));
        assertEquals(Species.ORIGINAL_HYBRID, o.state().species());
        assertTrue(o.state().hybridCurseBound());
    }

    @Test
    void geneAwakeningMakesTheWolfLayerBornOmega() {
        BloodlineContext vampire = ctx().withFaction(BaseFaction.VAMPIRE);
        for (Species sp : List.of(Species.NONE, Species.ORIGINAL)) {
            WolfState w = run(gene(st(sp)), GENE_AWAKENED_AS_VAMPIRE, vampire).state().wolf();
            assertEquals(WolfState.Lineage.BORN, w.lineage(), sp.name());
            assertEquals(WolfState.Rank.OMEGA, w.rank(), sp.name());
            assertTrue(w.latentGene());
        }
    }

    @Test
    void lineageAwakeningMakesTheWolfLayerBornOmegaAndGivesTheGene() {
        WolfState w = run(st(Species.ORIGINAL), RITE_OF_LINEAGE_AWAKEN, ctx().withFaction(BaseFaction.VAMPIRE)).state().wolf();
        assertEquals(WolfState.Lineage.BORN, w.lineage());
        assertEquals(WolfState.Rank.OMEGA, w.rank());
        assertTrue(w.latentGene());
        assertTrue(w.geneRolled());
    }

    @Test
    void refusalGeneMissing() {
        assertRefused(run(BloodlineState.NONE, GENE_AWAKENED_AS_VAMPIRE, ctx().withFaction(BaseFaction.VAMPIRE)), BloodlineState.NONE, "no_gene");
        assertRefused(run(st(Species.ORIGINAL), GENE_AWAKENED_AS_VAMPIRE, ctx().withFaction(BaseFaction.VAMPIRE)), st(Species.ORIGINAL), "no_gene");
    }

    @Test
    void hereticCannotBecomeHybrid() {
        BloodlineState s = st(Species.HERETIC);
        assertRefused(run(gene(s), GENE_AWAKENED_AS_VAMPIRE, ctx().withFaction(BaseFaction.VAMPIRE)), gene(s), "siphoner_hybrid");
        assertRefused(run(s, RITE_OF_LINEAGE_AWAKEN, ctx().withFaction(BaseFaction.VAMPIRE)), s, "siphoner_hybrid");
    }

    @Test
    void geneOnHumanDoesNotMakeHybrid() {
        assertNoChange(run(gene(BloodlineState.NONE), GENE_AWAKENED_AS_VAMPIRE, ctx()), gene(BloodlineState.NONE));
    }

    @Test
    void moonRiteUnbindsCurse() {
        for (Species sp : List.of(Species.HYBRID, Species.ORIGINAL_HYBRID)) {
            BloodlineState s = st(sp).toBuilder().hybridCurseBound(true).build();
            Outcome o = run(s, RITE_OF_THE_MOON, ctx());
            assertFalse(o.state().hybridCurseBound());
            assertEquals(sp, o.state().species());
            assertFalse(o.refused());
            assertTrue(o.actions().isEmpty());
        }
    }

    @Test
    void moonRiteIsRefusedWhereItDoesNothing() {
        BloodlineState vampire = st(Species.NONE);
        assertRefused(run(vampire, RITE_OF_THE_MOON, ctx().withFaction(BaseFaction.VAMPIRE)), vampire, "no_gene");
        assertRefused(run(gene(vampire), RITE_OF_THE_MOON, ctx().withFaction(BaseFaction.VAMPIRE)), gene(vampire), "not_original");
        for (Species sp : List.of(Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID)) {
            assertRefused(run(st(sp), RITE_OF_THE_MOON, ctx()), st(sp), "wolf_already_free");
            assertRefused(run(gene(st(sp)), RITE_OF_THE_MOON, ctx()), gene(st(sp)), "wolf_already_free");
        }
    }

    // ---- Cures ----

    @Test
    void cleansingHybridLeavesWerewolf() {
        BloodlineState s = st(Species.HYBRID).toBuilder().sire(U).hybridCurseBound(true).build();
        Outcome o = run(s, RITE_OF_CLEANSING_BLOOD, ctx().withFaction(BaseFaction.WEREWOLF));
        assertEquals(Species.NONE, o.state().species());
        assertNull(o.state().sire());
        assertFalse(o.state().hybridCurseBound());
        assertTrue(o.actions().isEmpty());
    }

    @Test
    void cleansingTribridKeepsWitch() {
        BloodlineState s = st(Species.TRIBRID).toBuilder().witchLayer(true).sire(U).build();
        Outcome o = run(s, RITE_OF_CLEANSING_BLOOD, ctx().withFaction(BaseFaction.WEREWOLF));
        assertEquals(Species.WITCH, o.state().species());
        assertTrue(o.state().witchLayer());
        assertNull(o.state().sire());
    }

    @Test
    void cleansingPlainVampireLeavesFaction() {
        Outcome o = run(BloodlineState.NONE, RITE_OF_CLEANSING_BLOOD, ctx().withFaction(BaseFaction.VAMPIRE));
        assertEquals(List.of(Action.LEAVE_FACTION), o.actions());
    }

    @Test
    void cleansingHereticBecomesSiphoner() {
        Outcome o = run(st(Species.HERETIC), RITE_OF_CLEANSING_BLOOD, ctx().withFaction(BaseFaction.VAMPIRE));
        assertEquals(Species.SIPHONER, o.state().species());
        assertEquals(List.of(Action.LEAVE_FACTION), o.actions());
    }

    private static final WolfState ALPHA_WOLF = new WolfState(WolfState.Lineage.BITTEN, WolfState.Rank.ALPHA, true, true,
            true, U, 400L, 55, true, java.util.Set.of("skill"));

    private static BloodlineState inTransitionWerewolf(Species sp) {
        return st(sp).toBuilder().witchLayer(sp == Species.WITCH).inTransition(true).transitionTicksLeft(500)
                .pendingSire(U).wolf(ALPHA_WOLF).build();
    }

    private static void assertWolfLayerGone(BloodlineState s) {
        assertEquals(WolfState.Lineage.NONE, s.wolf().lineage());
        assertEquals(WolfState.Rank.NONE, s.wolf().rank());
        assertNull(s.wolf().packAlpha());
        assertEquals(0, s.wolf().betaSince());
        assertEquals(0, s.wolf().defenderKills());
        assertFalse(s.wolf().stoleSpark());
        assertFalse(s.wolf().killedInnocent());
        assertTrue(s.wolf().grantedSkills().isEmpty());
        assertTrue(s.wolf().geneRolled());
        assertTrue(s.wolf().latentGene());
    }

    private static void assertTransitionGone(BloodlineState s) {
        assertFalse(s.inTransition());
        assertFalse(s.unstable());
        assertEquals(0, s.transitionTicksLeft());
        assertNull(s.pendingSire());
    }

    @Test
    void silverMoonMakesAHybridAPlainVampire() {
        BloodlineState s = inTransitionWerewolf(Species.HYBRID).toBuilder().sire(U).hybridCurseBound(true).build();
        Outcome o = run(s, RITE_OF_THE_SILVER_MOON, ctx().withFaction(BaseFaction.WEREWOLF));
        assertEquals(Species.NONE, o.state().species());
        assertEquals(U, o.state().sire());
        assertFalse(o.state().hybridCurseBound());
        assertEquals(List.of(Action.LEAVE_FACTION, Action.JOIN_VAMPIRE), o.actions());
        assertWolfLayerGone(o.state());
        assertTransitionGone(o.state());
    }

    @Test
    void silverMoonMakesATribridAPlainVampireWithoutMagic() {
        BloodlineState s = inTransitionWerewolf(Species.TRIBRID).toBuilder().witchLayer(true).sire(U).build();
        Outcome o = run(s, RITE_OF_THE_SILVER_MOON, ctx().withFaction(BaseFaction.WEREWOLF));
        assertEquals(Species.NONE, o.state().species());
        assertFalse(o.state().witchLayer());
        assertEquals(U, o.state().sire());
        assertEquals(List.of(Action.LEAVE_FACTION, Action.JOIN_VAMPIRE), o.actions());
        assertWolfLayerGone(o.state());
    }

    @Test
    void silverMoonOnWerewolfInTransitionClearsTransitionAndWolfLayer() {
        for (Species sp : List.of(Species.NONE, Species.WITCH, Species.SIPHONER)) {
            Outcome o = run(inTransitionWerewolf(sp), RITE_OF_THE_SILVER_MOON, ctx().withFaction(BaseFaction.WEREWOLF));
            assertEquals(sp, o.state().species());
            assertEquals(List.of(Action.LEAVE_FACTION), o.actions());
            assertTransitionGone(o.state());
            assertWolfLayerGone(o.state());
        }
        Outcome o = run(inTransitionWerewolf(Species.NONE), RITE_OF_THE_SILVER_MOON, ctx().withFaction(BaseFaction.WEREWOLF));
        assertNoChange(run(o.state(), DRANK_DOPPELGANGER_BLOOD, ctx()), o.state());
        assertNoChange(run(o.state(), TRANSITION_TIMEOUT, ctx()), o.state());
    }

    @Test
    void silverMoonOnPlainHumanOrVampireDoesNothing() {
        assertNoChange(run(BloodlineState.NONE, RITE_OF_THE_SILVER_MOON, ctx()), BloodlineState.NONE);
        assertNoChange(run(BloodlineState.NONE, RITE_OF_THE_SILVER_MOON, ctx().withFaction(BaseFaction.VAMPIRE)), BloodlineState.NONE);
    }

    @Test
    void refusalOriginalCannotBeCured() {
        for (Species sp : List.of(Species.ORIGINAL, Species.ORIGINAL_HYBRID)) {
            for (BloodlineEvent e : List.of(RITE_OF_CLEANSING_BLOOD, RITE_OF_THE_SILVER_MOON)) {
                assertRefused(run(st(sp), e, ctx()), st(sp), "original_cure");
            }
        }
    }

    @Test
    void secondOriginalBloodNoEffectOnHybrid() {
        for (Species sp : List.of(Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID)) {
            assertNoChange(run(st(sp), DIED_WITH_ORIGINAL_BLOOD, ctx().withFaction(BaseFaction.WEREWOLF).withBloodSource(U)), st(sp));
        }
    }

    @Test
    void aCureClearsTheWolfLayerButNotWhatTheyHeldOrChose() {
        WolfState wolf = ALPHA_WOLF.toBuilder().protectPath(false).preApex("tensura:human_saint").build();
        Outcome o = run(BloodlineState.NONE.toBuilder().wolf(wolf).build(), DRANK_THE_CURE, ctx().withFaction(BaseFaction.WEREWOLF));
        assertWolfLayerGone(o.state());
        assertTrue(o.state().wolf().heldSpark(), "the spark history must outlive the cure, or a cured Alpha could become a True Alpha");
        assertFalse(o.state().wolf().protectPath(), "their protection choice is theirs");
        assertEquals("tensura:human_saint", o.state().wolf().preApex(), "the race before the apex is where they go back to");
    }

    @Test
    void cureRemovesEverythingEvenOriginal() {
        BloodlineState s = st(Species.ORIGINAL_HYBRID).toBuilder().sire(U).hybridCurseBound(true).turnedAt(5)
                .markKills(3).hunterCurse(true).witchLayer(true).build();
        Outcome o = run(s, DRANK_THE_CURE, ctx().withFaction(BaseFaction.WEREWOLF));
        assertEquals(Species.NONE, o.state().species());
        assertNull(o.state().sire());
        assertFalse(o.state().hybridCurseBound());
        assertEquals(0, o.state().turnedAt());
        assertEquals(0, o.state().markKills());
        assertFalse(o.state().hunterCurse());
        assertFalse(o.state().witchLayer());
        assertEquals(List.of(Action.LEAVE_FACTION), o.actions());
    }

    @Test
    void cureKeepsTheHiddenGene() {
        WolfState wolf = WolfState.NONE.toBuilder().geneRolled(true).latentGene(true).build();
        BloodlineState s = st(Species.HYBRID).toBuilder().wolf(wolf).build();
        assertEquals(wolf, run(s, DRANK_THE_CURE, ctx().withFaction(BaseFaction.WEREWOLF)).state().wolf());
    }

    @Test
    void cureClearsTheTeenWolfLayerButKeepsTheGene() {
        BloodlineState s = BloodlineState.NONE.toBuilder().wolf(ALPHA_WOLF).build();
        Outcome o = run(s, DRANK_THE_CURE, ctx().withFaction(BaseFaction.WEREWOLF));
        assertWolfLayerGone(o.state());
        assertEquals(List.of(Action.LEAVE_FACTION), o.actions());
    }

    @Test
    void cureClearsATransitionInProgress() {
        Outcome o = run(inTransitionWerewolf(Species.NONE), DRANK_THE_CURE, ctx().withFaction(BaseFaction.WEREWOLF));
        assertTransitionGone(o.state());
        assertNoChange(run(o.state(), DRANK_DOPPELGANGER_BLOOD, ctx()), o.state());
        assertNoChange(run(o.state(), TRANSITION_TIMEOUT, ctx()), o.state());
    }

    @Test
    void cureResetsSiphonedPowerAndThirst() {
        BloodlineState s = st(Species.HERETIC).toBuilder().siphonedPower(300).thirst(3).build();
        Outcome o = run(s, DRANK_THE_CURE, ctx().withFaction(BaseFaction.VAMPIRE));
        assertEquals(0, o.state().siphonedPower());
        assertEquals(20, o.state().thirst());
    }

    @Test
    void cureOnPlainHumanDoesNothing() {
        assertNoChange(run(BloodlineState.NONE, DRANK_THE_CURE, ctx()), BloodlineState.NONE);
    }

    @Test
    void cureOnWitchWithoutFactionKeepsFaction() {
        Outcome o = run(st(Species.WITCH).toBuilder().witchLayer(true).build(), DRANK_THE_CURE, ctx());
        assertEquals(Species.NONE, o.state().species());
        assertFalse(o.state().witchLayer());
        assertTrue(o.actions().isEmpty());
    }

    // ---- Leaving the base faction / death ----

    @Test
    void leavingBaseFactionDropsLayer() {
        assertEquals(Species.NONE, run(st(Species.HYBRID).toBuilder().sire(U).build(), LEFT_BASE_FACTION, ctx()).state().species());
        assertNull(run(st(Species.HYBRID).toBuilder().sire(U).build(), LEFT_BASE_FACTION, ctx()).state().sire());
        assertEquals(Species.SIPHONER, run(st(Species.HERETIC), LEFT_BASE_FACTION, ctx()).state().species());
        assertEquals(Species.NONE, run(st(Species.ORIGINAL), LEFT_BASE_FACTION, ctx()).state().species());
        assertEquals(Species.WITCH, run(st(Species.TRIBRID).toBuilder().witchLayer(true).build(), LEFT_BASE_FACTION, ctx()).state().species());
        assertEquals(Species.NONE, run(st(Species.HUNTER_OF_THE_FIVE).toBuilder().markKills(3).build(), LEFT_BASE_FACTION, ctx()).state().species());
    }

    @Test
    void leavingBaseFactionOnWerewolfBasedStatesClearsWolfLayerAndTransition() {
        BloodlineContext werewolf = ctx().withFaction(BaseFaction.WEREWOLF);
        for (Species sp : List.of(Species.NONE, Species.WITCH, Species.SIPHONER, Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID)) {
            Outcome o = run(inTransitionWerewolf(sp), LEFT_BASE_FACTION, werewolf);
            assertWolfLayerGone(o.state());
            assertTransitionGone(o.state());
            assertTrue(o.actions().isEmpty());
        }
        Outcome plain = run(inTransitionWerewolf(Species.NONE), LEFT_BASE_FACTION, werewolf);
        assertNoChange(run(plain.state(), DRANK_DOPPELGANGER_BLOOD, ctx()), plain.state());
        assertNoChange(run(plain.state(), TRANSITION_TIMEOUT, ctx()), plain.state());
        assertEquals(Species.WITCH, run(inTransitionWerewolf(Species.WITCH), LEFT_BASE_FACTION, werewolf).state().species());
    }

    @Test
    void leavingBaseFactionAsPlainVampireKeepsTheWolfLayer() {
        BloodlineState s = BloodlineState.NONE.toBuilder().wolf(ALPHA_WOLF).build();
        assertNoChange(run(s, LEFT_BASE_FACTION, ctx().withFaction(BaseFaction.VAMPIRE)), s);
    }

    @Test
    void leavingBaseFactionKeepsWitchAndSiphoner() {
        assertNoChange(run(st(Species.WITCH), LEFT_BASE_FACTION, ctx()), st(Species.WITCH));
        assertNoChange(run(st(Species.SIPHONER), LEFT_BASE_FACTION, ctx()), st(Species.SIPHONER));
    }

    @Test
    void deathResetsSiphonedPower() {
        Outcome o = run(st(Species.SIPHONER).toBuilder().siphonedPower(50).build(), DIED, ctx());
        assertEquals(0, o.state().siphonedPower());
        assertEquals(Species.SIPHONER, o.state().species());
    }

    @Test
    void deathKeepsEverythingElse() {
        BloodlineState s = st(Species.HYBRID).toBuilder().sire(U).inTransition(true).markKills(2).build();
        assertNoChange(run(s, DIED, ctx()), s);
    }

    // ---- Witches and siphoners ----

    @Test
    void ancestralCallingMakesWitchOrSiphoner() {
        Outcome w = run(BloodlineState.NONE, ANCESTRAL_CALLING_WITCH, ctx().withGameTime(9));
        assertEquals(Species.WITCH, w.state().species());
        assertTrue(w.state().witchLayer());
        assertEquals(9, w.state().turnedAt());
        Outcome sip = run(BloodlineState.NONE, ANCESTRAL_CALLING_SIPHONER, ctx().withFaction(BaseFaction.WEREWOLF));
        assertEquals(Species.SIPHONER, sip.state().species());
        assertFalse(sip.state().witchLayer());
    }

    @Test
    void ancestralCallingOnlyNoFactionOrWerewolf() {
        for (BloodlineEvent e : List.of(ANCESTRAL_CALLING_WITCH, ANCESTRAL_CALLING_SIPHONER)) {
            assertRefused(run(BloodlineState.NONE, e, ctx().withFaction(BaseFaction.VAMPIRE)), BloodlineState.NONE, "vampire_no_magic");
            assertRefused(run(BloodlineState.NONE, e, ctx().withFaction(BaseFaction.HUNTER)), BloodlineState.NONE, "has_faction");
            assertRefused(run(BloodlineState.NONE, e, ctx().withHumanLike(false)), BloodlineState.NONE, "not_human_like");
        }
        assertRefused(run(st(Species.HYBRID), ANCESTRAL_CALLING_WITCH, ctx().withFaction(BaseFaction.WEREWOLF)), st(Species.HYBRID), "has_species");
    }

    // ---- Hunters of the Five ----

    @Test
    void riteOfTheFiveMarksHunter() {
        Outcome o = run(BloodlineState.NONE, RITE_OF_THE_FIVE, ctx().withFaction(BaseFaction.HUNTER).withFiveCount(4).withGameTime(300));
        assertEquals(Species.HUNTER_OF_THE_FIVE, o.state().species());
        assertEquals(0, o.state().markKills());
        assertEquals(300, o.state().lastVampireKill());
    }

    @Test
    void refusalFiveAlreadyHasSpecies() {
        BloodlineState s = st(Species.HUNTER_OF_THE_FIVE).toBuilder().markKills(4).build();
        assertRefused(run(s, RITE_OF_THE_FIVE, ctx().withFaction(BaseFaction.HUNTER)), s, "has_species");
        BloodlineState witch = st(Species.WITCH);
        assertRefused(run(witch, RITE_OF_THE_FIVE, ctx().withFaction(BaseFaction.HUNTER)), witch, "has_species");
    }

    @Test
    void riteOfTheFiveAcceptsAPotential() {
        BloodlineContext hunter = ctx().withFaction(BaseFaction.HUNTER).withFiveCount(4).withGameTime(600);
        Outcome o = run(st(Species.POTENTIAL).toBuilder().markKills(2).build(), RITE_OF_THE_FIVE, hunter);
        assertFalse(o.refused());
        assertEquals(Species.HUNTER_OF_THE_FIVE, o.state().species());
        assertEquals(0, o.state().markKills());
        assertEquals(600, o.state().turnedAt());
        assertRefused(run(st(Species.POTENTIAL), RITE_OF_THE_FIVE, hunter.withFiveCount(5)), st(Species.POTENTIAL), "five_full");
    }

    @Test
    void refusalFiveFull() {
        assertRefused(run(BloodlineState.NONE, RITE_OF_THE_FIVE, ctx().withFaction(BaseFaction.HUNTER).withFiveCount(5)), BloodlineState.NONE, "five_full");
        assertRefused(run(BloodlineState.NONE, RITE_OF_THE_FIVE, ctx().withFaction(BaseFaction.VAMPIRE).withFiveCount(1)), BloodlineState.NONE, "not_hunter");
        assertRefused(run(BloodlineState.NONE, RITE_OF_THE_FIVE, ctx().withFaction(BaseFaction.HUNTER).withHumanLike(false)), BloodlineState.NONE, "not_human_like");
    }

    @Test
    void markGrowsOnPreyKill() {
        BloodlineState s = st(Species.HUNTER_OF_THE_FIVE).toBuilder().markKills(2).build();
        Outcome o = run(s, KILLED_PREY, ctx().withGameTime(1234));
        assertEquals(3, o.state().markKills());
        assertEquals(1234, o.state().lastVampireKill());
        assertEquals(Species.HUNTER_OF_THE_FIVE, o.state().species());
    }

    @Test
    void potentialActivatesOnFirstKill() {
        Outcome o = run(st(Species.POTENTIAL), KILLED_PREY, ctx().withGameTime(50));
        assertEquals(Species.HUNTER_OF_THE_FIVE, o.state().species());
        assertEquals(1, o.state().markKills());
        assertEquals(50, o.state().lastVampireKill());
        assertEquals(50, o.state().turnedAt());
    }

    @Test
    void preyKillByUnmarkedPlayerDoesNothing() {
        assertNoChange(run(BloodlineState.NONE, KILLED_PREY, ctx()), BloodlineState.NONE);
    }

    @Test
    void markLostToPreyKill() {
        Outcome o = run(st(Species.HUNTER_OF_THE_FIVE).toBuilder().markKills(7).build(), KILLED_BY_PREY, ctx());
        assertEquals(Species.NONE, o.state().species());
        assertEquals(0, o.state().markKills());
    }

    @Test
    void naturalDeathKeepsMark() {
        BloodlineState s = st(Species.HUNTER_OF_THE_FIVE).toBuilder().markKills(7).build();
        assertNoChange(run(s, DIED, ctx()), s);
    }

    @Test
    void chosenAsPotential() {
        Outcome o = run(BloodlineState.NONE, CHOSEN_AS_POTENTIAL, ctx().withFaction(BaseFaction.HUNTER));
        assertEquals(Species.POTENTIAL, o.state().species());
        assertRefused(run(BloodlineState.NONE, CHOSEN_AS_POTENTIAL, ctx().withFaction(BaseFaction.VAMPIRE)), BloodlineState.NONE, "not_hunter");
    }

    @Test
    void preyKillingMarkedHunterIsCursed() {
        assertTrue(run(st(Species.ORIGINAL), KILLED_MARKED_HUNTER, ctx().withFaction(BaseFaction.VAMPIRE)).state().hunterCurse());
        assertTrue(run(st(Species.ORIGINAL), KILLED_MARKED_HUNTER, ctx()).state().hunterCurse());
        assertTrue(run(BloodlineState.NONE, KILLED_MARKED_HUNTER, ctx().withFaction(BaseFaction.WEREWOLF)).state().hunterCurse());
        assertTrue(run(BloodlineState.NONE, KILLED_MARKED_HUNTER, ctx().withFaction(BaseFaction.VAMPIRE)).state().hunterCurse());
        for (Species sp : List.of(Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID, Species.HERETIC)) {
            assertTrue(run(st(sp), KILLED_MARKED_HUNTER, ctx()).state().hunterCurse(), sp.name());
        }
        assertFalse(run(BloodlineState.NONE, KILLED_MARKED_HUNTER, ctx()).state().hunterCurse());
        assertFalse(run(st(Species.WITCH), KILLED_MARKED_HUNTER, ctx()).state().hunterCurse());
        assertFalse(run(st(Species.SIPHONER), KILLED_MARKED_HUNTER, ctx().withFaction(BaseFaction.WEREWOLF)).state().hunterCurse());
    }

    @Test
    void curseLifts() {
        BloodlineState s = BloodlineState.NONE.toBuilder().hunterCurse(true).build();
        assertFalse(run(s, HUNTER_CURSE_LIFTED, ctx()).state().hunterCurse());
    }

    // ---- Species change stamping ----

    @Test
    void sameSpeciesDoesNotRestampTurnedAt() {
        BloodlineState s = st(Species.HYBRID).toBuilder().turnedAt(10).hybridCurseBound(true).build();
        assertEquals(10, run(s, RITE_OF_THE_MOON, ctx().withGameTime(999)).state().turnedAt());
    }

    // ---- Rite of Severance (R101b) ----

    private static final UUID SIRE = UUID.fromString("00000000-0000-0000-0000-0000000000b2");

    @Test
    void severanceBreaksTheBondAndKeepsTheSire() {
        BloodlineState sired = st(Species.HYBRID).toBuilder().sire(SIRE).build();
        Outcome o = run(sired, RITE_OF_SEVERANCE, ctx().withBloodSource(SIRE));
        assertFalse(o.refused());
        assertTrue(o.state().bondBroken());
        assertNull(o.state().boundSire());
        assertEquals(SIRE, o.state().sire());
        assertEquals(sired.species(), o.state().species());
        assertTrue(o.actions().isEmpty());
    }

    @Test
    void severanceRefusals() {
        BloodlineState sired = st(Species.HYBRID).toBuilder().sire(SIRE).build();
        assertRefused(run(BloodlineState.NONE, RITE_OF_SEVERANCE, ctx().withBloodSource(SIRE)), BloodlineState.NONE, "not_sired");
        assertRefused(run(sired, RITE_OF_SEVERANCE, ctx()), sired, "wrong_sire_blood");
        assertRefused(run(sired, RITE_OF_SEVERANCE, ctx().withBloodSource(U)), sired, "wrong_sire_blood");
        BloodlineState severed = sired.toBuilder().severedSire(SIRE).build();
        assertRefused(run(severed, RITE_OF_SEVERANCE, ctx().withBloodSource(SIRE)), severed, "bond_already_broken");
    }

    // ---- A True Alpha keeps the rank through every cure (plan 10) ----

    private static BloodlineState wolfOf(WolfState.Rank rank) {
        WolfState w = WolfState.NONE.toBuilder().lineage(WolfState.Lineage.BITTEN).rank(rank).geneRolled(true).latentGene(true)
                .defenderKills(300).grantedSkills(java.util.Set.of("tensura:commander")).build();
        return BloodlineState.NONE.toBuilder().wolf(w).build();
    }

    @Test
    void theCureAndTheSilverMoonKeepATrueAlpha() {
        BloodlineState ta = wolfOf(WolfState.Rank.TRUE_ALPHA);
        for (Outcome o : new Outcome[] {run(ta, DRANK_THE_CURE, ctx().withFaction(BaseFaction.WEREWOLF)),
                run(ta, RITE_OF_THE_SILVER_MOON, ctx().withFaction(BaseFaction.WEREWOLF))}) {
            assertFalse(o.refused());
            assertTrue(o.actions().contains(Action.LEAVE_FACTION));
            WolfState w = o.state().wolf();
            assertEquals(WolfState.Rank.TRUE_ALPHA, w.rank());
            assertEquals(WolfState.Lineage.BITTEN, w.lineage());
            assertEquals(java.util.Set.of("tensura:commander"), w.grantedSkills());
            assertNull(w.packAlpha());
        }
    }

    @Test
    void theCureAndTheSilverMoonStillWipeEveryOtherRank() {
        for (WolfState.Rank r : new WolfState.Rank[] {WolfState.Rank.ALPHA, WolfState.Rank.BETA, WolfState.Rank.OMEGA}) {
            BloodlineState s = wolfOf(r);
            for (Outcome o : new Outcome[] {run(s, DRANK_THE_CURE, ctx().withFaction(BaseFaction.WEREWOLF)),
                    run(s, RITE_OF_THE_SILVER_MOON, ctx().withFaction(BaseFaction.WEREWOLF))}) {
                WolfState w = o.state().wolf();
                assertEquals(WolfState.Rank.NONE, w.rank(), r.name());
                assertEquals(WolfState.Lineage.NONE, w.lineage(), r.name());
                assertTrue(w.latentGene(), "the gene stays");
            }
        }
    }

    @Test
    void theCureKeepsATrueAlphaHybridsRankToo() {
        BloodlineState hybrid = wolfOf(WolfState.Rank.TRUE_ALPHA).toBuilder().species(Species.HYBRID).build();
        assertEquals(WolfState.Rank.TRUE_ALPHA, run(hybrid, RITE_OF_THE_SILVER_MOON, ctx().withFaction(BaseFaction.WEREWOLF)).state().wolf().rank());
        assertEquals(WolfState.Rank.TRUE_ALPHA, run(hybrid, DRANK_THE_CURE, ctx().withFaction(BaseFaction.WEREWOLF)).state().wolf().rank());
    }

    // ---- The True Cure (R171): the same change as The Cure, under its own event ----

    @Test
    void theTrueCureMakesAnOriginalHumanAndLeavesTheFaction() {
        BloodlineState s = st(Species.ORIGINAL).toBuilder().sire(null).build();
        Outcome o = run(s, DRANK_THE_TRUE_CURE, ctx().withFaction(BaseFaction.VAMPIRE));
        assertEquals(Species.NONE, o.state().species());
        assertEquals(List.of(Action.LEAVE_FACTION), o.actions());
    }

    @Test
    void theTrueCureMakesAnOriginalHybridAndAHybridHumanToo() {
        for (Species sp : new Species[] {Species.ORIGINAL_HYBRID, Species.HYBRID, Species.TRIBRID}) {
            Outcome o = run(st(sp).toBuilder().hybridCurseBound(true).turnedAt(5).build(), DRANK_THE_TRUE_CURE, ctx().withFaction(BaseFaction.WEREWOLF));
            assertEquals(Species.NONE, o.state().species(), sp.name());
            assertFalse(o.state().hybridCurseBound(), sp.name());
            assertEquals(0, o.state().turnedAt(), sp.name());
            assertEquals(List.of(Action.LEAVE_FACTION), o.actions(), sp.name());
        }
    }

    @Test
    void theTrueCureClearsTheWolfLayerAndKeepsTheGeneLikeTheCure() {
        WolfState wolf = WolfState.NONE.toBuilder().geneRolled(true).latentGene(true).build();
        BloodlineState s = BloodlineState.NONE.toBuilder().wolf(wolf).build();
        assertEquals(wolf, run(s, DRANK_THE_TRUE_CURE, ctx().withFaction(BaseFaction.WEREWOLF)).state().wolf());
        assertWolfLayerGone(run(BloodlineState.NONE.toBuilder().wolf(ALPHA_WOLF).build(), DRANK_THE_TRUE_CURE, ctx().withFaction(BaseFaction.WEREWOLF)).state());
    }

    @Test
    void theTrueCureOnAHumanDoesNothing() {
        assertNoChange(run(BloodlineState.NONE, DRANK_THE_TRUE_CURE, ctx()), BloodlineState.NONE);
    }

    @Test
    void theTrueCureAndTheCureAgreeForEverySpeciesAndFaction() {
        for (Species sp : Species.values()) {
            for (BaseFaction f : BaseFaction.values()) {
                BloodlineState s = st(sp);
                assertEquals(run(s, DRANK_THE_CURE, ctx().withFaction(f)), run(s, DRANK_THE_TRUE_CURE, ctx().withFaction(f)), sp + " " + f);
            }
        }
    }

    @Test
    void aCuredOriginalLeavesTheirRecordedSireAloneSoNobodyIsRehomed() {
        BloodlineState s = st(Species.ORIGINAL).toBuilder().sire(null).knownLine(U).build();
        assertEquals(U, run(s, DRANK_THE_TRUE_CURE, ctx().withFaction(BaseFaction.VAMPIRE)).state().knownLine(), "what they discovered is theirs");
    }
    // ---- Augustines (plan 18c, R200) ----

    @Test
    void theRiteAndTheSyringeMakeAPlainVampireAnAugustine() {
        for (BloodlineEvent e : List.of(RITE_OF_AUGUSTINE, AUGUSTINE_SYRINGE)) {
            Outcome o = run(BloodlineState.NONE.toBuilder().sire(U).build(), e, ctx().withFaction(BaseFaction.VAMPIRE));
            assertFalse(o.refused(), e.name());
            assertEquals(Species.AUGUSTINE, o.state().species());
            assertEquals(U, o.state().sire(), "the sire is kept");
            assertEquals(List.of(), o.actions(), "no faction action: they are a vampire already");
        }
    }

    @Test
    void anAugustineIsRefusedWithTheRightKey() {
        BloodlineContext vamp = ctx().withFaction(BaseFaction.VAMPIRE);
        assertRefused(run(BloodlineState.NONE, RITE_OF_AUGUSTINE, ctx()), BloodlineState.NONE, "not_vampire");
        assertRefused(run(BloodlineState.NONE, AUGUSTINE_SYRINGE, ctx().withFaction(BaseFaction.WEREWOLF)), BloodlineState.NONE, "not_vampire");
        for (Species sp : List.of(Species.ORIGINAL, Species.ORIGINAL_HYBRID, Species.HYBRID, Species.HERETIC, Species.TRIBRID, Species.AUGUSTINE, Species.WITCH, Species.SIPHONER)) {
            BloodlineState s = st(sp);
            assertRefused(run(s, RITE_OF_AUGUSTINE, vamp), s, "has_species");
        }
        BloodlineState witchLayer = BloodlineState.NONE.toBuilder().witchLayer(true).build();
        assertRefused(run(witchLayer, RITE_OF_AUGUSTINE, vamp), witchLayer, "has_species");
        BloodlineState ghoul = BloodlineState.NONE.toBuilder().ghoul(true).build();
        assertRefused(run(ghoul, AUGUSTINE_SYRINGE, vamp), ghoul, "ghoul");
        BloodlineState moving = BloodlineState.NONE.toBuilder().inTransition(true).build();
        assertTrue(run(moving, AUGUSTINE_SYRINGE, vamp).refused());
    }

    @Test
    void theCuresTakeAnAugustineBackToAHuman() {
        BloodlineState aug = st(Species.AUGUSTINE).toBuilder().sire(U).thirst(5).build();
        BloodlineContext vamp = ctx().withFaction(BaseFaction.VAMPIRE);
        Outcome cleansed = run(aug, RITE_OF_CLEANSING_BLOOD, vamp);
        assertEquals(Species.NONE, cleansed.state().species());
        assertNull(cleansed.state().sire());
        assertEquals(List.of(Action.LEAVE_FACTION), cleansed.actions());
        Outcome drank = run(aug, DRANK_THE_CURE, vamp);
        assertEquals(Species.NONE, drank.state().species());
        assertEquals(List.of(Action.LEAVE_FACTION), drank.actions());
        Outcome left = run(aug, LEFT_BASE_FACTION, vamp);
        assertEquals(Species.NONE, left.state().species());
        assertNull(left.state().sire());
        // the silver moon is for werewolves: it does nothing to an Augustine
        assertNoChange(run(aug, RITE_OF_THE_SILVER_MOON, vamp), aug);
    }

    @Test
    void anAugustineCannotAwakenAsAHybrid() {
        BloodlineState aug = st(Species.AUGUSTINE).toBuilder().wolf(WolfState.NONE.toBuilder().latentGene(true).geneRolled(true).build()).build();
        BloodlineContext vamp = ctx().withFaction(BaseFaction.VAMPIRE);
        assertRefused(run(aug, RITE_OF_LINEAGE_AWAKEN, vamp), aug, "augustine_hybrid");
        assertRefused(run(aug, GENE_AWAKENED_AS_VAMPIRE, vamp), aug, "augustine_hybrid");
    }

    @Test
    void anAugustineIsPreyAndOfTheVampireSide() {
        assertTrue(BloodlineRules.isVampireSpecies(Species.AUGUSTINE));
        BloodlineState aug = st(Species.AUGUSTINE);
        assertTrue(run(aug, KILLED_MARKED_HUNTER, ctx().withFaction(BaseFaction.VAMPIRE)).state().hunterCurse(), "an Augustine is prey (R81)");
        assertTrue(BloodlineRules.isPlainVampireLike(Species.NONE) && BloodlineRules.isPlainVampireLike(Species.AUGUSTINE));
        for (Species sp : Species.values()) {
            if (sp != Species.NONE && sp != Species.AUGUSTINE) {
                assertFalse(BloodlineRules.isPlainVampireLike(sp), sp.name());
            }
        }
    }

    @Test
    void anAugustineKeepsTheirSpeciesThroughTheTurningAndSanguinare() {
        BloodlineState aug = st(Species.AUGUSTINE);
        assertNoChange(run(aug, SANGUINARE_FINISHED, ctx()), aug);
        BloodlineState marked = run(aug, DRANK_VAMPIRE_BLOOD, ctx().withFaction(BaseFaction.VAMPIRE).withGameTime(5)).state();
        assertEquals(aug, marked, "a vampire is not marked by vampire blood");
    }
    /** No event leaves an Augustine as something it should not be: it stays one, or goes back to nothing through a cure; never a hybrid or another species. */
    @Test
    void everyEventLeavesAnAugustineAnAugustineOrAHuman() {
        BloodlineState aug = st(Species.AUGUSTINE).toBuilder().sire(U).build();
        for (BloodlineEvent e : BloodlineEvent.values()) {
            for (BaseFaction faction : List.of(BaseFaction.VAMPIRE, BaseFaction.NONE)) {
                BloodlineContext c = ctx().withFaction(faction).withGameTime(5);
                Outcome o = run(aug, e, c);
                Species after = o.state().species();
                assertTrue(after == Species.AUGUSTINE || after == Species.NONE, e + " in " + faction + " made an Augustine " + after);
                if (e == RITE_OF_AUGUSTINE || e == AUGUSTINE_SYRINGE) {
                    assertTrue(o.refused(), e + " made an Augustine of an Augustine");
                }
                assertEquals(after == Species.AUGUSTINE ? U : o.state().sire(), o.state().sire(), e + " lost the sire of an Augustine who stayed one");
            }
        }
        // the cures end it; nothing else does
        for (BloodlineEvent e : List.of(DRANK_THE_CURE, DRANK_THE_TRUE_CURE)) {
            assertEquals(Species.NONE, run(aug, e, ctx().withFaction(BaseFaction.VAMPIRE)).state().species(), e + " did not end it");
        }
        for (BloodlineEvent e : List.of(DIED, RITE_OF_SEVERANCE, SANGUINARE_FINISHED, DIED_WITH_VAMPIRE_BLOOD, TURNING_FED, TURNING_FAILED, TURNING_GAVE_UP, DRANK_VAMPIRE_BLOOD, LEFT_BASE_FACTION)) {
            Species after = run(aug, e, ctx().withFaction(BaseFaction.VAMPIRE).withGameTime(5).withBloodSource(U)).state().species();
            if (e == LEFT_BASE_FACTION) {
                assertEquals(Species.NONE, after, "leaving the vampires did not end the species");
            } else {
                assertEquals(Species.AUGUSTINE, after, e + " ended the species");
            }
        }
    }

    @Test
    void theTurningEventsDoNothingToAnAugustineWhoIsNotInOne() {
        BloodlineState aug = st(Species.AUGUSTINE);
        for (BloodlineEvent e : List.of(TURNING_FED, TURNING_FAILED, TURNING_GAVE_UP)) {
            assertNoChange(run(aug, e, ctx().withFaction(BaseFaction.VAMPIRE)), aug);
        }
        assertNoChange(run(aug, DIED_WITH_VAMPIRE_BLOOD, ctx().withFaction(BaseFaction.VAMPIRE).withGameTime(5)), aug);
    }

    @Test
    void theSpeciesChangeKeepsTheSireAndTheLine() {
        BloodlineState sired = BloodlineState.NONE.toBuilder().sire(U).turnedAt(7).build();
        BloodlineState after = run(sired, RITE_OF_AUGUSTINE, ctx().withFaction(BaseFaction.VAMPIRE)).state();
        assertEquals(Species.AUGUSTINE, after.species());
        assertEquals(U, after.sire(), "the sire was lost");
    }}

package net.ofatech.supernaturalbloodlines.core.bloodline;

import static net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent.ANCESTRAL_CALLING_SIPHONER;
import static net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent.ANCESTRAL_CALLING_WITCH;
import static net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent.DIED_WITH_VAMPIRE_LINEAGE;
import static net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent.JOINED_VAMPIRE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class MagicGeneRulesTest {
    private static BloodlineContext ctx() {
        return BloodlineContext.defaults();
    }

    private static BloodlineState witchWerewolf(boolean lineage) {
        return BloodlineState.NONE.toBuilder().species(Species.WITCH).witchLayer(true)
                .magic(new MagicGenes(true, false, lineage, true)).build();
    }

    // ---- the Rite of Ancestral Calling sets the matching gene, known (R511) ----

    @Test
    void aNonCarrierBecomesAWitchAndNowHasTheWitchGeneKnown() {
        Outcome o = BloodlineRules.apply(BloodlineState.NONE, ANCESTRAL_CALLING_WITCH, ctx());
        assertEquals(Species.WITCH, o.state().species());
        assertTrue(o.state().magic().witch() && o.state().magic().rolled());
        assertEquals(Set.of(Genes.WITCH), o.state().revealedGenes());
    }

    @Test
    void aNonCarrierBecomesASiphonerAndNowHasTheSiphonerGeneKnown() {
        Outcome o = BloodlineRules.apply(BloodlineState.NONE, ANCESTRAL_CALLING_SIPHONER, ctx());
        assertEquals(Species.SIPHONER, o.state().species());
        assertTrue(o.state().magic().siphoner() && !o.state().magic().witch());
        assertEquals(Set.of(Genes.SIPHONER), o.state().revealedGenes());
    }

    @Test
    void theCallingKeepsTheLineageGeneAndWhatWasKnown() {
        BloodlineState s = BloodlineState.NONE.toBuilder().magic(new MagicGenes(false, false, true, true)).revealedGenes(Set.of(Genes.WEREWOLF)).build();
        BloodlineState after = BloodlineRules.apply(s, ANCESTRAL_CALLING_WITCH, ctx()).state();
        assertTrue(after.magic().lineage() && after.magic().witch());
        assertEquals(Set.of(Genes.WEREWOLF, Genes.WITCH), after.revealedGenes());
    }

    @Test
    void aRefusedCallingChangesNoGene() {
        for (BaseFaction f : new BaseFaction[] {BaseFaction.VAMPIRE, BaseFaction.HUNTER}) {
            Outcome o = BloodlineRules.apply(BloodlineState.NONE, ANCESTRAL_CALLING_WITCH, ctx().withFaction(f));
            assertTrue(o.refused());
            assertEquals(BloodlineState.NONE, o.state());
        }
    }

    // ---- a witch who turns vampire still loses magic; the gene alone does nothing (R512) ----

    @Test
    void aWitchCarrierWhoJoinsTheVampiresStillLosesMagicAndAlonetheLineageDoesNothing() {
        BloodlineState after = BloodlineRules.apply(witchWerewolf(true), JOINED_VAMPIRE, ctx().withFaction(BaseFaction.VAMPIRE)).state();
        assertEquals(Species.NONE, after.species());
        assertFalse(after.witchLayer());
        BloodlineState lineageOnly = BloodlineState.NONE.toBuilder().magic(new MagicGenes(false, false, true, true)).build();
        assertEquals(lineageOnly, BloodlineRules.apply(lineageOnly, DIED_WITH_VAMPIRE_LINEAGE, ctx().withFaction(BaseFaction.WEREWOLF)).state(), "a human werewolf with the lineage alone stays as they are");
    }

    // ---- the lineage death (R512) ----

    @Test
    void aWitchWerewolfWithTheLineageGeneWakesAsATribridAtDeath() {
        Outcome o = BloodlineRules.apply(witchWerewolf(true), DIED_WITH_VAMPIRE_LINEAGE, ctx().withFaction(BaseFaction.WEREWOLF).withGameTime(77));
        assertFalse(o.refused());
        assertEquals(Species.TRIBRID, o.state().species());
        assertEquals(77, o.state().turnedAt());
        assertTrue(o.state().witchLayer(), "a tribrid keeps the witch layer (R70)");
        assertFalse(o.state().inTransition());
        assertTrue(o.actions().isEmpty(), "the same state change as the end of the hybrid transition: no faction change, no kill");
        assertTrue(o.state().magic().lineage() && o.state().magic().witch());
        assertTrue(o.state().revealedGenes().contains(Genes.VAMPIRE_LINEAGE), "the vampire side waking shows the gene");
    }

    @Test
    void theLineageDeathChangesNothingWithoutEachOfItsParts() {
        BloodlineContext wolf = ctx().withFaction(BaseFaction.WEREWOLF);
        assertEquals(witchWerewolf(false), BloodlineRules.apply(witchWerewolf(false), DIED_WITH_VAMPIRE_LINEAGE, wolf).state(), "no lineage gene");
        assertEquals(witchWerewolf(true), BloodlineRules.apply(witchWerewolf(true), DIED_WITH_VAMPIRE_LINEAGE, ctx()).state(), "no werewolf side");
        assertEquals(witchWerewolf(true), BloodlineRules.apply(witchWerewolf(true), DIED_WITH_VAMPIRE_LINEAGE, ctx().withFaction(BaseFaction.VAMPIRE)).state(), "a vampire is not woken again");
        BloodlineState wolfOnly = BloodlineState.NONE.toBuilder().magic(new MagicGenes(false, false, true, true)).build();
        assertEquals(wolfOnly, BloodlineRules.apply(wolfOnly, DIED_WITH_VAMPIRE_LINEAGE, wolf).state(), "a werewolf who is no witch");
        BloodlineState siphoner = BloodlineState.NONE.toBuilder().species(Species.SIPHONER).magic(new MagicGenes(false, true, true, true)).build();
        assertEquals(siphoner, BloodlineRules.apply(siphoner, DIED_WITH_VAMPIRE_LINEAGE, wolf).state(), "a siphoner stays out of it, as in R62");
    }

    @Test
    void anExistingHybridTypeOrARunningTransitionIsLeftAlone() {
        BloodlineContext wolf = ctx().withFaction(BaseFaction.WEREWOLF);
        BloodlineState tribrid = witchWerewolf(true).toBuilder().species(Species.TRIBRID).build();
        assertEquals(tribrid, BloodlineRules.apply(tribrid, DIED_WITH_VAMPIRE_LINEAGE, wolf).state());
        BloodlineState moving = witchWerewolf(true).toBuilder().inTransition(true).transitionTicksLeft(100).build();
        assertEquals(moving, BloodlineRules.apply(moving, DIED_WITH_VAMPIRE_LINEAGE, wolf).state());
    }

    @Test
    void withoutWerewolvesTheEventIsAQuietNoOp() {
        BloodlineContext noWolves = ctx().withFaction(BaseFaction.WEREWOLF).withWerewolvesLoaded(false);
        Outcome o = BloodlineRules.apply(witchWerewolf(true), DIED_WITH_VAMPIRE_LINEAGE, noWolves);
        assertTrue(o.refused(), "the hybrid types need Werewolves");
        assertEquals(witchWerewolf(true), o.state());
    }

    @Test
    void theNormalRouteStillWorksForEveryone() {
        // R64: a witch-werewolf with no lineage gene still becomes a tribrid through Doppelgänger blood in the transition
        BloodlineState moving = witchWerewolf(false).toBuilder().inTransition(true).transitionTicksLeft(100).pendingSire(java.util.UUID.randomUUID()).build();
        assertEquals(Species.TRIBRID, BloodlineRules.apply(moving, BloodlineEvent.DRANK_DOPPELGANGER_BLOOD, ctx()).state().species());
    }
}

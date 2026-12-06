package net.ofatech.supernaturalbloodlines.core.bloodline;

import static net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent.ANCESTRAL_CALLING_SIPHONER;
import static net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent.ANCESTRAL_CALLING_WITCH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class MagicGenesTest {
    private static final double WITCH = 0.10;
    private static final double SIPHONER = 0.03;
    private static final double LINEAGE = 0.02;

    private static MagicGenes roll(double magic, double lineage) {
        return MagicGenes.roll(magic, lineage, WITCH, SIPHONER, LINEAGE);
    }

    @Test
    void theRollMakesWitchThenSiphonerNeverBoth() {
        assertEquals(new MagicGenes(true, false, false, true), roll(0.0, 0.99));
        assertEquals(new MagicGenes(true, false, false, true), roll(0.0999, 0.99));
        assertEquals(new MagicGenes(false, true, false, true), roll(0.10, 0.99), "the roll must be below the witch chance: at it, a siphoner");
        assertEquals(new MagicGenes(false, true, false, true), roll(0.1299, 0.99));
        assertEquals(new MagicGenes(false, false, false, true), roll(0.13, 0.99), "at the end of both bands: none");
        assertEquals(new MagicGenes(false, false, false, true), roll(0.99, 0.99));
    }

    @Test
    void theLineageHasItsOwnRoll() {
        assertTrue(roll(0.99, 0.0).lineage());
        assertTrue(roll(0.99, 0.0199).lineage());
        assertFalse(roll(0.99, 0.02).lineage(), "the chance itself is not enough");
        assertTrue(roll(0.0, 0.0).witch() && roll(0.0, 0.0).lineage(), "the lineage sits next to the Witch gene");
    }

    @Test
    void aZeroChanceIsNeverARollAndEveryRollCountsAsRolled() {
        assertEquals(new MagicGenes(false, false, false, true), MagicGenes.roll(0.0, 0.0, 0, 0, 0));
        assertEquals(new MagicGenes(true, false, true, true), MagicGenes.roll(0.99, 0.99, 1, 1, 1), "a chance of 1 always wins, and the Witch gene keeps the Siphoner out");
        for (double a = 0; a < 1; a += 0.05) {
            assertFalse(MagicGenes.roll(a, a, 0.5, 0.5, 0.5).siphoner() && MagicGenes.roll(a, a, 0.5, 0.5, 0.5).witch());
        }
    }

    @Test
    void theTwoMagicGenesNeverSitTogetherWhateverIsSet() {
        assertEquals(new MagicGenes(false, true, false, false), new MagicGenes(true, false, false, false).withSiphoner(true));
        assertEquals(new MagicGenes(true, false, false, false), new MagicGenes(false, true, false, false).withWitch(true));
        assertEquals(new MagicGenes(true, false, false, false), new MagicGenes(true, true, false, false), "the constructor keeps the exclusion, the Witch gene wins");
        assertEquals(new MagicGenes(false, true, true, false), new MagicGenes(false, true, false, false).withLineage(true), "the lineage is independent");
        assertEquals(new MagicGenes(false, false, false, false), new MagicGenes(true, false, false, false).withWitch(false));
    }

    @Test
    void withAndHasAddressTheThreeGenesAndNothingElse() {
        MagicGenes m = MagicGenes.NONE.with(Genes.WITCH, true).with(Genes.VAMPIRE_LINEAGE, true);
        assertTrue(m.has(Genes.WITCH) && m.has(Genes.VAMPIRE_LINEAGE) && !m.has(Genes.SIPHONER));
        assertSame(m, m.with(Genes.RIPPER, true), "a gene that is not magic changes nothing");
        assertFalse(m.has(Genes.WEREWOLF));
    }

    @Test
    void migrationGivesEachExistingKindItsGeneKnownAndRolled() {
        BloodlineState witch = MagicGenes.migrate(BloodlineState.NONE.toBuilder().species(Species.WITCH).witchLayer(true).build());
        assertEquals(new MagicGenes(true, false, false, true), witch.magic());
        assertEquals(Set.of(Genes.WITCH), witch.revealedGenes());

        BloodlineState siphoner = MagicGenes.migrate(BloodlineState.NONE.toBuilder().species(Species.SIPHONER).build());
        assertEquals(new MagicGenes(false, true, false, true), siphoner.magic());
        assertEquals(Set.of(Genes.SIPHONER), siphoner.revealedGenes());

        BloodlineState heretic = MagicGenes.migrate(BloodlineState.NONE.toBuilder().species(Species.HERETIC).build());
        assertEquals(new MagicGenes(false, true, false, true), heretic.magic(), "a heretic was a siphoner");
        assertEquals(Set.of(Genes.SIPHONER), heretic.revealedGenes());

        BloodlineState tribrid = MagicGenes.migrate(BloodlineState.NONE.toBuilder().species(Species.TRIBRID).witchLayer(true).build());
        assertEquals(new MagicGenes(true, false, true, true), tribrid.magic(), "a tribrid is a witch with a vampire lineage");
        assertEquals(Set.of(Genes.WITCH, Genes.VAMPIRE_LINEAGE), tribrid.revealedGenes());
    }

    @Test
    void migrationKeepsWhatWasAlreadyKnownAndLeavesEveryoneElseToTheRoll() {
        BloodlineState known = BloodlineState.NONE.toBuilder().species(Species.WITCH).witchLayer(true).revealedGenes(Set.of(Genes.WEREWOLF)).build();
        assertEquals(Set.of(Genes.WEREWOLF, Genes.WITCH), MagicGenes.migrate(known).revealedGenes());
        for (Species sp : new Species[] {Species.NONE, Species.ORIGINAL, Species.HYBRID, Species.ORIGINAL_HYBRID, Species.AUGUSTINE, Species.HUNTER_OF_THE_FIVE}) {
            BloodlineState s = BloodlineState.NONE.toBuilder().species(sp).build();
            assertSame(s, MagicGenes.migrate(s), sp + " has no matching gene: the roll decides");
        }
    }

    @Test
    void migrationNeverOverwritesARolledOrCommandedGene() {
        BloodlineState rolled = BloodlineState.NONE.toBuilder().species(Species.WITCH).witchLayer(true).magic(new MagicGenes(false, false, false, true)).build();
        assertSame(rolled, MagicGenes.migrate(rolled), "rolled with no gene: an admin or the roll said so");
        BloodlineState done = MagicGenes.migrate(BloodlineState.NONE.toBuilder().species(Species.SIPHONER).build());
        assertSame(done, MagicGenes.migrate(done), "a second login changes nothing");
    }

    @Test
    void theAncestralCallingTableForACarrierAndForEveryoneElse() {
        for (double roll : new double[] {0.0, 0.24, 0.25, 0.99}) {
            assertEquals(ANCESTRAL_CALLING_WITCH, MagicGenes.calling(new MagicGenes(true, false, false, true), roll, 1.0), "a Witch carrier is a witch for sure, roll " + roll);
            assertEquals(ANCESTRAL_CALLING_SIPHONER, MagicGenes.calling(new MagicGenes(false, true, false, true), roll, 0.0), "a Siphoner carrier is a siphoner for sure, roll " + roll);
        }
        assertEquals(ANCESTRAL_CALLING_SIPHONER, MagicGenes.calling(MagicGenes.NONE, 0.2499, 0.25), "no gene: the old roll, under the chance a siphoner");
        assertEquals(ANCESTRAL_CALLING_WITCH, MagicGenes.calling(MagicGenes.NONE, 0.25, 0.25), "no gene: at the chance a witch");
        assertEquals(ANCESTRAL_CALLING_WITCH, MagicGenes.calling(new MagicGenes(false, false, true, true), 0.99, 0.25), "the lineage alone changes nothing");
        assertEquals(ANCESTRAL_CALLING_WITCH, MagicGenes.calling(MagicGenes.NONE, 0.0, 0.0), "chance 0 never a siphoner");
        assertEquals(ANCESTRAL_CALLING_SIPHONER, MagicGenes.calling(MagicGenes.NONE, 0.9999, 1.0), "chance 1 always a siphoner");
    }
}

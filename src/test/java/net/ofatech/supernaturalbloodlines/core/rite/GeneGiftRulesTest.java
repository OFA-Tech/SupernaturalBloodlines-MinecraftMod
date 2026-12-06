package net.ofatech.supernaturalbloodlines.core.rite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState;
import org.junit.jupiter.api.Test;

class GeneGiftRulesTest {
    private static BloodlineState with(MagicGenes m) {
        return BloodlineState.NONE.toBuilder().magic(m).build();
    }

    @Test
    void onlyTheGiftableGenesHaveARite() {
        assertTrue(GeneGiftRules.giftable(Genes.WITCH) && GeneGiftRules.giftable(Genes.SIPHONER)
                && GeneGiftRules.giftable(Genes.WEREWOLF) && GeneGiftRules.giftable(Genes.VAMPIRE_LINEAGE));
        assertFalse(GeneGiftRules.giftable(Genes.DOPPELGANGER), "lore-locked");
        assertFalse(GeneGiftRules.giftable(Genes.RIPPER), "lore-locked");
    }

    @Test
    void theWitchGeneIsRefusedToACarrierOfIt() {
        assertEquals(GeneGiftRules.ALREADY, GeneGiftRules.refusal(Genes.WITCH, with(new MagicGenes(true, false, false, true))));
        assertNull(GeneGiftRules.refusal(Genes.WITCH, BloodlineState.NONE));
    }

    @Test
    void theTwoMagicGenesRefuseEachOther() {
        assertEquals(GeneGiftRules.EXCLUDED, GeneGiftRules.refusal(Genes.WITCH, with(new MagicGenes(false, true, false, true))));
        assertEquals(GeneGiftRules.EXCLUDED, GeneGiftRules.refusal(Genes.SIPHONER, with(new MagicGenes(true, false, false, true))));
        assertNull(GeneGiftRules.refusal(Genes.SIPHONER, with(new MagicGenes(false, false, true, true))), "the lineage gene is no obstacle");
        assertEquals(GeneGiftRules.ALREADY, GeneGiftRules.refusal(Genes.SIPHONER, with(new MagicGenes(false, true, false, true))));
    }

    @Test
    void theWerewolfAndLineageGenesRefuseOnlyACarrier() {
        BloodlineState wolf = BloodlineState.NONE.toBuilder().wolf(WolfState.NONE.toBuilder().geneRolled(true).latentGene(true).build()).build();
        assertEquals(GeneGiftRules.ALREADY, GeneGiftRules.refusal(Genes.WEREWOLF, wolf));
        assertNull(GeneGiftRules.refusal(Genes.WEREWOLF, BloodlineState.NONE));
        assertEquals(GeneGiftRules.ALREADY, GeneGiftRules.refusal(Genes.VAMPIRE_LINEAGE, with(new MagicGenes(false, false, true, true))));
        assertNull(GeneGiftRules.refusal(Genes.VAMPIRE_LINEAGE, with(new MagicGenes(true, false, false, true))));
    }

    @Test
    void whoMayCastEachRite() {
        for (Species s : Species.values()) {
            boolean witch = s == Species.WITCH || s == Species.TRIBRID;
            assertEquals(witch, GeneGiftRules.casterMay(Genes.WITCH, s, false), "Kindred Magic: " + s);
            boolean magic = witch || s == Species.SIPHONER || s == Species.HERETIC;
            assertEquals(magic, GeneGiftRules.casterMay(Genes.SIPHONER, s, false), "Drained Vessel: " + s);
        }
        assertTrue(GeneGiftRules.casterMay(Genes.WEREWOLF, Species.NONE, true), "Moonblood: a werewolf");
        assertFalse(GeneGiftRules.casterMay(Genes.WEREWOLF, Species.NONE, false), "Moonblood: not a human");
        assertFalse(GeneGiftRules.casterMay(Genes.WEREWOLF, Species.WITCH, false));
    }

    @Test
    void theOldBloodIsRefusedToTheRootOfALineAndToACarrierAndNeedsAnOriginalsBottle() {
        for (Species root : List.of(Species.ORIGINAL, Species.ORIGINAL_HYBRID)) {
            BloodlineState original = BloodlineState.NONE.toBuilder().species(root).build();
            assertEquals(GeneGiftRules.ORIGINAL_ROOT, GeneGiftRules.refusal(Genes.VAMPIRE_LINEAGE, original), root.name());
        }
        assertNull(GeneGiftRules.refusal(Genes.VAMPIRE_LINEAGE, BloodlineState.NONE.toBuilder().species(Species.WITCH).build()));
        assertNull(GeneGiftRules.refusal(Genes.WITCH, BloodlineState.NONE.toBuilder().species(Species.ORIGINAL).build()), "only the Old Blood asks who is the root");
        for (BloodKind kind : BloodKind.values()) {
            boolean old = kind == BloodKind.ORIGINAL || kind == BloodKind.ORIGINAL_HYBRID;
            assertEquals(old, GeneGiftRules.oldEnough(kind), kind.name());
        }
    }

    @Test
    void anyWitchTypeMayWorkTheOldBlood() {
        for (Species s : Species.values()) {
            boolean magic = s == Species.WITCH || s == Species.TRIBRID || s == Species.SIPHONER || s == Species.HERETIC;
            assertEquals(magic, GeneGiftRules.casterMay(Genes.VAMPIRE_LINEAGE, s, false), s.name());
        }
    }

    @Test
    void theGiftedGeneIsSetAndKnownAndNothingElseChanges() {
        BloodlineState lineageOnly = with(new MagicGenes(false, false, true, true));
        BloodlineState after = GeneGiftRules.give(Genes.WITCH, lineageOnly);
        assertTrue(after.magic().witch() && after.magic().lineage() && after.magic().rolled());
        assertTrue(after.revealedGenes().contains(Genes.WITCH));
        assertEquals(Species.NONE, after.species(), "a gene is not a species");

        BloodlineState wolf = GeneGiftRules.give(Genes.WEREWOLF, BloodlineState.NONE);
        assertTrue(wolf.wolf().latentGene() && wolf.wolf().geneRolled());
        assertTrue(wolf.revealedGenes().contains(Genes.WEREWOLF));
        assertEquals(BloodlineState.NONE.magic(), wolf.magic());
        assertEquals(BloodlineState.NONE, GeneGiftRules.give(Genes.RIPPER, BloodlineState.NONE), "not giftable: no change");
    }
}

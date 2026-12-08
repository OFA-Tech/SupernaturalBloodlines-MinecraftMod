package net.ofatech.supernaturalbloodlines.core.witch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import org.junit.jupiter.api.Test;

/** R875, R876: what a witch family and a rare trait do, and that none of it works for anyone who is not a witch kind. */
class WitchLineTest {
    private static MagicGenes family(String f) {
        return MagicGenes.NONE.withLine(f, Set.of());
    }

    private static MagicGenes trait(String... t) {
        return MagicGenes.NONE.withLine("", Set.of(t));
    }

    @Test
    void noLineChangesNothing() {
        assertEquals(1.0, WitchLine.maxFactor(MagicGenes.NONE, true));
        assertEquals(1.0, WitchLine.regenFactor(MagicGenes.NONE, true, false));
        assertEquals(1.0, WitchLine.spellPower(MagicGenes.NONE, true, "incendia"));
        assertEquals(1.0, WitchLine.spellCost(MagicGenes.NONE, true, "incendia"));
        assertEquals(1.0, WitchLine.siphonFactor(MagicGenes.NONE, true));
    }

    @Test
    void aFamilyOrTraitIsDormantForAnyoneWhoIsNotAWitchKind() {
        MagicGenes everything = MagicGenes.NONE.withLine(Genes.FAMILY_MIKAELSON, Set.copyOf(Genes.TRAITS));
        assertEquals(1.0, WitchLine.maxFactor(everything, false));
        assertEquals(1.0, WitchLine.regenFactor(everything, false, true));
        assertEquals(1.0, WitchLine.spellPower(everything, false, "incendia"));
        assertEquals(1.0, WitchLine.spellCost(everything, false, "incendia"));
        assertEquals(1.0, WitchLine.siphonFactor(family(Genes.FAMILY_PARKER), false));
        assertFalse(WitchLine.curseImmune(everything, false), "a necromancer who is no witch kind is not immune");
        assertFalse(WitchLine.ancient(everything, false));
    }

    @Test
    void bennettRefillsFastestMikaelsonHasTheBiggestPool() {
        assertEquals(1.5, WitchLine.regenFactor(family(Genes.FAMILY_BENNETT), true, false), 1e-9);
        assertEquals(1.0, WitchLine.maxFactor(family(Genes.FAMILY_BENNETT), true), 1e-9);
        assertEquals(1.25, WitchLine.maxFactor(family(Genes.FAMILY_MIKAELSON), true), 1e-9);
        for (String f : Genes.FAMILIES) {
            assertTrue(WitchLine.regenFactor(family(f), true, false) <= 1.5 && WitchLine.maxFactor(family(f), true) <= 1.25, f + " must not beat the two headline numbers");
        }
    }

    @Test
    void aFamilyHelpsOnlyItsOwnSchool() {
        MagicGenes bennett = family(Genes.FAMILY_BENNETT);
        for (String key : new String[] {"healing", "motus", "bulla"}) {
            assertEquals(1.15, WitchLine.spellPower(bennett, true, key), 1e-9, key);
            assertEquals(0.85, WitchLine.spellCost(bennett, true, key), 1e-9, key);
        }
        assertEquals(1.0, WitchLine.spellPower(bennett, true, "incendia"));
        assertEquals(1.0, WitchLine.spellCost(bennett, true, "incendia"));
        assertEquals(1.15, WitchLine.spellPower(family(Genes.FAMILY_MIKAELSON), true, "lightning"), 1e-9);
        assertEquals(1.15, WitchLine.spellPower(family(Genes.FAMILY_LABONAIR), true, "vados"), 1e-9);
        assertEquals(1.0, WitchLine.spellPower(family(Genes.FAMILY_PARKER), true, "incendia"), "Parker has no school, it siphons");
    }

    @Test
    void parkerSiphonsMore() {
        assertEquals(1.25, WitchLine.siphonFactor(family(Genes.FAMILY_PARKER), true), 1e-9);
        assertEquals(1.0, WitchLine.siphonFactor(family(Genes.FAMILY_PARKER), false));
        assertEquals(1.0, WitchLine.siphonFactor(family(Genes.FAMILY_BENNETT), true));
    }

    @Test
    void claireRefillsBestNearAnAltar() {
        MagicGenes claire = family(Genes.FAMILY_CLAIRE);
        double far = WitchLine.regenFactor(claire, true, false);
        double near = WitchLine.regenFactor(claire, true, true);
        assertTrue(far > 1.0 && near > far, "far " + far + " near " + near);
        assertEquals(1.75, near, 1e-9);
        assertEquals(WitchLine.regenFactor(family(Genes.FAMILY_BENNETT), true, true), WitchLine.regenFactor(family(Genes.FAMILY_BENNETT), true, false), "no other family cares about the altar");
    }

    @Test
    void theTraitsDoWhatTheyName() {
        assertEquals(1.5, WitchLine.maxFactor(trait(Genes.TRAIT_FIRST_BORN), true), 1e-9);
        assertEquals(1.15, WitchLine.spellPower(trait(Genes.TRAIT_POTENT_MAGIC), true, "stone_cannon"), 1e-9);
        assertTrue(WitchLine.curseImmune(trait(Genes.TRAIT_NECROMANCER), true));
        assertFalse(WitchLine.curseImmune(trait(Genes.TRAIT_FIRST_BORN), true));
        assertTrue(WitchLine.ancient(trait(Genes.TRAIT_ANCIENT_MAGIC), true));
        assertFalse(WitchLine.ancient(trait(Genes.TRAIT_POTENT_MAGIC), true));
    }

    @Test
    void theManaPoolMathMultipliesFamilyAndTraitThroughTheTier() {
        MagicGenes both = MagicGenes.NONE.withLine(Genes.FAMILY_MIKAELSON, Set.of(Genes.TRAIT_FIRST_BORN));
        assertEquals(100 * 1.25 * 1.5, WitchLine.manaMax(100, 0, both, true), 1e-9);
        assertEquals((100 + 75) * 1.25 * 1.5, WitchLine.manaMax(100, 3, both, true), 1e-9, "the tier bonus is part of the pool the factors multiply");
        assertEquals(175, WitchLine.manaMax(100, 3, both, false), 1e-9, "a human has the plain number");
        assertEquals(2.0 * 1.5 * 2.0, WitchLine.regenPerSecond(2.0, family(Genes.FAMILY_BENNETT), true, false, 2.0), 1e-9, "the celestial factor multiplies the family's");
        assertEquals(2.0, WitchLine.regenPerSecond(2.0, MagicGenes.NONE, true, false, 1.0), 1e-9);
    }

    @Test
    void potentMagicAndAFamilyMultiply() {
        MagicGenes both = MagicGenes.NONE.withLine(Genes.FAMILY_MIKAELSON, Set.of(Genes.TRAIT_POTENT_MAGIC));
        assertEquals(1.15 * 1.15, WitchLine.spellPower(both, true, "incendia"), 1e-9);
    }
}

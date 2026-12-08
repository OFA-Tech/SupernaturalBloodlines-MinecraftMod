package net.ofatech.supernaturalbloodlines.core.witch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The numbers of the witch spells (R780-R784): tier, mana, which pool pays, who may be a target, the catalogue. */
class WitchRulesTest {
    @Test
    void tiersComeFromTheCastCount() {
        assertEquals(0, WitchTier.of(0));
        assertEquals(0, WitchTier.of(19));
        assertEquals(1, WitchTier.of(20));
        assertEquals(1, WitchTier.of(59));
        assertEquals(2, WitchTier.of(60));
        assertEquals(2, WitchTier.of(149));
        assertEquals(3, WitchTier.of(150));
        assertEquals(3, WitchTier.of(100000));
        assertEquals(0, WitchTier.of(-5), "a bad saved count is Beginner");
    }

    @Test
    void tierRaisesPowerAreaAndCostAndOnlySaintIsSilent() {
        assertEquals(1.0, WitchTier.power(0), 1e-9);
        assertEquals(1.75, WitchTier.power(3), 1e-9);
        assertEquals(1.45, WitchTier.area(3), 1e-9);
        assertEquals(1.45, WitchTier.costFactor(3), 1e-9);
        assertEquals(75, WitchTier.bonusMana(3));
        assertFalse(WitchTier.silent(2));
        assertTrue(WitchTier.silent(3));
        assertEquals(80, WitchTier.cooldownTicks(4, 0));
        assertEquals(60, WitchTier.cooldownTicks(4, 3), "Saint recovers a quarter faster");
        assertEquals(3, WitchTier.of(9999), "the clamp");
        assertEquals(1.75, WitchTier.power(99), 1e-9, "a tier past Saint is Saint");
    }

    @Test
    void theTensuraBoostRisesWithTheTier() {
        assertEquals(-0.10, WitchBoost.costChange(0), 1e-9);
        assertEquals(-0.25, WitchBoost.costChange(3), 1e-9);
        assertEquals(0.10, WitchBoost.chantChange(0), 1e-9);
        assertEquals(0.40, WitchBoost.chantChange(3), 1e-9);
        assertEquals(0.10, WitchBoost.regenChange(0), 1e-9);
        assertEquals(0.05, WitchBoost.elementChange(0), 1e-9);
        assertEquals(0.20, WitchBoost.elementChange(3), 1e-9);
        assertEquals(WitchBoost.elementChange(3), WitchBoost.elementChange(9), 1e-9, "past Saint is Saint");
        assertTrue(WitchBoost.costChange(3) > -1.0, "the cost never reaches zero");
    }

    @Test
    void manaRegeneratesToTheCapAndNeverBelowZero() {
        assertEquals(12.0, WitchMana.regen(10, 100, 2.0, 1), 1e-9);
        assertEquals(100.0, WitchMana.regen(99, 100, 2.0, 5), 1e-9);
        assertEquals(100.0, WitchMana.regen(150, 100, 2.0, 1), 1e-9, "a lowered cap pulls it down");
        assertEquals(0.0, WitchMana.regen(-4, 100, 0.0, 1), 1e-9);
        assertEquals(100.0, WitchMana.max(100, 0), 1e-9);
        assertEquals(175.0, WitchMana.max(100, 3), 1e-9);
        assertTrue(WitchMana.has(8, 8));
        assertFalse(WitchMana.has(7.99, 8));
        assertEquals(0.0, WitchMana.take(5, 8), 1e-9, "taking more than there is leaves none");
    }

    @Test
    void oneSourcePaysAndNeverTwo() {
        assertEquals(WitchCost.Source.SIPHON, WitchCost.source(true, true, true));
        assertEquals(WitchCost.Source.SIPHON, WitchCost.source(true, false, false));
        assertEquals(WitchCost.Source.MAGICULE, WitchCost.source(false, true, true));
        assertEquals(WitchCost.Source.MANA, WitchCost.source(false, true, false), "Tensura without storage pays in mana");
        assertEquals(WitchCost.Source.MANA, WitchCost.source(false, false, false));
    }

    @Test
    void theAmountPerSource() {
        assertEquals(8.0, WitchCost.amount(WitchCost.Source.MANA, 8, 0, 5, 10, 1.0), 1e-9);
        assertEquals(40.0, WitchCost.amount(WitchCost.Source.SIPHON, 8, 0, 5, 10, 1.0), 1e-9);
        assertEquals(80.0, WitchCost.amount(WitchCost.Source.MAGICULE, 8, 0, 5, 10, 1.0), 1e-9);
        assertEquals(68.0, WitchCost.amount(WitchCost.Source.MAGICULE, 8, 0, 5, 10, 0.85), 1e-9, "Tensura's cost multiplier counts");
        assertEquals(250.0, WitchCost.amount(WitchCost.Source.SIPHON, 50, 0, 5, 10, 0.5), 1e-9, "the multiplier is Tensura's: siphon ignores it");
        assertEquals(11.6, WitchCost.amount(WitchCost.Source.MANA, 8, 3, 5, 10, 1.0), 1e-9, "Saint costs 45 % more");
    }

    @Test
    void theCatalogueIsTheSpecs() {
        assertEquals(18, SpellCatalogue.ALL.size(), "the thirteen of R780, the four of R879 and the ancient one");
        Set<String> keys = new HashSet<>();
        Set<String> chants = new HashSet<>();
        for (int i = 0; i < 17; i++) {
            SpellCatalogue.Spell s = SpellCatalogue.ALL.get(i);
            assertEquals("S-SPL-" + (i + 1), s.skill());
            assertEquals("", s.trait(), s.key() + " is learned on the skill map, not given by a trait");
        }
        for (SpellCatalogue.Spell s : SpellCatalogue.ALL) {
            assertTrue(keys.add(s.key()) && chants.add(s.incantation()), s.key());
            assertTrue(s.baseCost() > 0 && s.cooldownSeconds() > 0, s.key());
        }
        SpellCatalogue.Spell ancient = SpellCatalogue.byKey("desiccation");
        assertEquals("", ancient.skill(), "the ancient spell has no node: the trait gives it");
        assertEquals(SpellCatalogue.TRAIT_ANCIENT, ancient.trait());
        assertTrue(ancient.offensive());
        assertEquals(null, SpellCatalogue.bySkill(""), "a spell with no node is not found by an empty node id");
        assertEquals(30.0, SpellCatalogue.byKey("phasmatos_tribum").baseCost());
        assertEquals("S-SPL-14", SpellCatalogue.byKey("phasmatos_tribum").skill());
        assertEquals(18.0, SpellCatalogue.byKey("pain_infliction").baseCost());
        assertTrue(SpellCatalogue.byKey("pain_infliction").offensive());
        assertEquals("S-SPL-16", SpellCatalogue.byKey("ostende_mihi").skill());
        assertEquals("Ostende mihi maleficas!", SpellCatalogue.byKey("ostende_mihi").incantation());
        assertEquals(1.0, SpellCatalogue.byKey("revelio_lunaris").baseCost(), "near free");
        assertFalse(SpellCatalogue.byKey("revelio_lunaris").offensive() || SpellCatalogue.byKey("ostende_mihi").offensive() || SpellCatalogue.byKey("phasmatos_tribum").offensive());
        assertEquals(8.0, SpellCatalogue.byKey("incendia").baseCost());
        assertEquals(50.0, SpellCatalogue.byKey("vados").baseCost());
        assertEquals(60, SpellCatalogue.byKey("vados").cooldownSeconds());
        assertEquals("Fluctus inpulsa!", SpellCatalogue.byKey("fluctus_inpulsa").incantation());
        assertEquals(SpellCatalogue.Element.EARTH, SpellCatalogue.byKey("stone_cannon").element());
        assertFalse(SpellCatalogue.byKey("healing").offensive());
        assertFalse(SpellCatalogue.byKey("scutum").offensive());
        assertTrue(SpellCatalogue.bySkill("S-SPL-13").offensive());
        assertEquals("vados", SpellCatalogue.bySkill("S-SPL-13").key());
        assertEquals(null, SpellCatalogue.bySkill("S-WIT-1"));
        assertEquals(null, SpellCatalogue.byKey("fireball"));
    }

    @Test
    void whoMayBeATarget() {
        assertTrue(TargetRules.fair(true, true, false, false, false, false));
        assertFalse(TargetRules.fair(false, true, false, false, false, false), "dead");
        assertFalse(TargetRules.fair(true, false, false, false, false, false), "another level");
        assertFalse(TargetRules.fair(true, true, true, false, false, false), "the caster's own pet");
        assertFalse(TargetRules.fair(true, true, false, true, true, true), "creative or spectator");
        assertFalse(TargetRules.fair(true, true, false, false, true, false), "a player with PvP off");
        assertTrue(TargetRules.fair(true, true, false, false, true, true));
    }
}

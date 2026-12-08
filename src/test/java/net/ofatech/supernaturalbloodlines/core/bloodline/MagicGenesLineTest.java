package net.ofatech.supernaturalbloodlines.core.bloodline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** R873, R874: the hidden witch family and the rare traits live in {@link MagicGenes}, are rolled once, and never disturb the older genes. */
class MagicGenesLineTest {
    private static final Map<String, Double> FAMILY = new LinkedHashMap<>();
    private static final Map<String, Double> TRAIT = new LinkedHashMap<>();

    static {
        for (String f : Genes.FAMILIES) {
            FAMILY.put(f, 0.05);
        }
        TRAIT.put(Genes.TRAIT_FIRST_BORN, 0.05);
        TRAIT.put(Genes.TRAIT_ANCIENT_MAGIC, 0.005);
        TRAIT.put(Genes.TRAIT_NECROMANCER, 0.01);
        TRAIT.put(Genes.TRAIT_POTENT_MAGIC, 0.05);
    }

    @Test
    void theFamilyRollWalksTheFiveBandsInOrderAndTheRestIsNone() {
        assertEquals(Genes.FAMILY_BENNETT, MagicGenes.rollFamily(0.0, FAMILY));
        assertEquals(Genes.FAMILY_BENNETT, MagicGenes.rollFamily(0.0499, FAMILY));
        assertEquals(Genes.FAMILY_MIKAELSON, MagicGenes.rollFamily(0.05, FAMILY), "at the end of a band the next one starts: strictly below counts");
        assertEquals(Genes.FAMILY_PARKER, MagicGenes.rollFamily(0.10, FAMILY));
        assertEquals(Genes.FAMILY_LABONAIR, MagicGenes.rollFamily(0.1501, FAMILY));
        assertEquals(Genes.FAMILY_CLAIRE, MagicGenes.rollFamily(0.2499, FAMILY));
        assertEquals("", MagicGenes.rollFamily(0.25, FAMILY));
        assertEquals("", MagicGenes.rollFamily(0.99, FAMILY));
    }

    @Test
    void aChanceOfZeroNeverRollsAFamilyAndTheBandsNeverPassOne() {
        Map<String, Double> none = new LinkedHashMap<>();
        Genes.FAMILIES.forEach(f -> none.put(f, 0.0));
        assertEquals("", MagicGenes.rollFamily(0.0, none));
        Map<String, Double> all = new LinkedHashMap<>();
        Genes.FAMILIES.forEach(f -> all.put(f, 1.0));
        assertEquals(Genes.FAMILY_BENNETT, MagicGenes.rollFamily(0.999, all), "a chance of 1 for the first always wins");
    }

    @Test
    void eachTraitHasItsOwnRollSoSeveralCanMeet() {
        double[] rolls = {0.0, 0.0, 0.0, 0.0};
        int[] i = {0};
        assertEquals(Set.copyOf(Genes.TRAITS), MagicGenes.rollTraits(() -> rolls[i[0]++], TRAIT));
        double[] high = {0.99, 0.99, 0.99, 0.99};
        i[0] = 0;
        assertEquals(Set.of(), MagicGenes.rollTraits(() -> high[i[0]++], TRAIT));
        double[] mix = {0.04, 0.5, 0.009, 0.06};
        i[0] = 0;
        assertEquals(Set.of(Genes.TRAIT_FIRST_BORN, Genes.TRAIT_NECROMANCER), MagicGenes.rollTraits(() -> mix[i[0]++], TRAIT));
    }

    @Test
    void theLineIsStoredWithTheGenesAndKeepsWhatWasThereBefore() {
        MagicGenes m = new MagicGenes(true, false, true, true).withLine(Genes.FAMILY_PARKER, Set.of(Genes.TRAIT_FIRST_BORN));
        assertTrue(m.witch() && m.lineage() && m.rolled() && m.lineRolled());
        assertEquals(Genes.FAMILY_PARKER, m.family());
        assertTrue(m.has(Genes.FAMILY_PARKER) && !m.has(Genes.FAMILY_BENNETT) && m.has(Genes.TRAIT_FIRST_BORN) && !m.has(Genes.TRAIT_POTENT_MAGIC));
        MagicGenes after = m.withSiphoner(false).withLineage(false).withWitch(true);
        assertEquals(Genes.FAMILY_PARKER, after.family(), "changing the older genes keeps the family");
        assertTrue(after.traits().contains(Genes.TRAIT_FIRST_BORN) && after.lineRolled());
    }

    @Test
    void aFamilyIsExclusiveAndTraitsAddAndRemove() {
        MagicGenes m = MagicGenes.NONE.with(Genes.FAMILY_BENNETT, true).with(Genes.FAMILY_CLAIRE, true);
        assertEquals(Genes.FAMILY_CLAIRE, m.family(), "one family at a time");
        assertEquals(MagicGenes.NONE.family(), m.with(Genes.FAMILY_BENNETT, false).with(Genes.FAMILY_CLAIRE, false).family(), "clearing the carried one leaves none");
        assertEquals(Genes.FAMILY_CLAIRE, m.with(Genes.FAMILY_BENNETT, false).family(), "clearing one that is not carried changes nothing");
        MagicGenes t = MagicGenes.NONE.with(Genes.TRAIT_NECROMANCER, true).with(Genes.TRAIT_POTENT_MAGIC, true);
        assertEquals(Set.of(Genes.TRAIT_NECROMANCER, Genes.TRAIT_POTENT_MAGIC), t.traits());
        assertEquals(Set.of(Genes.TRAIT_POTENT_MAGIC), t.with(Genes.TRAIT_NECROMANCER, false).traits());
    }

    @Test
    void aParkerRollsTheSiphonerGeneOnceMoreButNobodyElseDoes() {
        MagicGenes parker = new MagicGenes(false, false, false, true).withLine(Genes.FAMILY_PARKER, Set.of());
        assertTrue(parker.parkerBonus(0.0299, 0.03).siphoner());
        assertFalse(parker.parkerBonus(0.03, 0.03).siphoner(), "the roll must be below the chance");
        assertSame(parker, parker.parkerBonus(0.99, 0.03));
        MagicGenes witch = parker.withWitch(true);
        assertSame(witch, witch.parkerBonus(0.0, 1.0), "a witch gene is never turned into a siphoner");
        MagicGenes siphoner = parker.withSiphoner(true);
        assertSame(siphoner, siphoner.parkerBonus(0.0, 1.0));
        MagicGenes bennett = new MagicGenes(false, false, false, true).withLine(Genes.FAMILY_BENNETT, Set.of());
        assertSame(bennett, bennett.parkerBonus(0.0, 1.0));
        assertTrue(parker.parkerBonus(0.0, 1.0).rolled() && parker.parkerBonus(0.0, 1.0).family().equals(Genes.FAMILY_PARKER));
    }

    @Test
    void theOldFourArgumentFormStillMeansNoFamilyNoTraitAndNotRolled() {
        MagicGenes old = new MagicGenes(true, false, false, true);
        assertEquals("", old.family());
        assertTrue(old.traits().isEmpty());
        assertFalse(old.lineRolled(), "a player from before the line was rolled is rolled at the next login");
    }

    @Test
    void aSaveFromBeforeTheLineLoadsAndANewOneRoundTrips() {
        MagicGenes old = MagicGenes.CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow();
        assertEquals(MagicGenes.NONE, old);
        MagicGenes m = new MagicGenes(false, true, false, true).withLine(Genes.FAMILY_LABONAIR, Set.of(Genes.TRAIT_ANCIENT_MAGIC, Genes.TRAIT_POTENT_MAGIC));
        var json = MagicGenes.CODEC.encodeStart(JsonOps.INSTANCE, m).getOrThrow();
        assertEquals(m, MagicGenes.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void anUnknownFamilyOrTraitInASaveIsDropped() {
        JsonObject o = new JsonObject();
        o.addProperty("family", "windsor");
        var traits = new com.google.gson.JsonArray();
        traits.add("first_born_of_nobody");
        traits.add(Genes.TRAIT_NECROMANCER);
        o.add("traits", traits);
        MagicGenes m = MagicGenes.CODEC.parse(JsonOps.INSTANCE, o).getOrThrow();
        assertEquals("", m.family());
        assertEquals(Set.of(Genes.TRAIT_NECROMANCER), m.traits());
    }

    @Test
    void theGenePageKnowsTheNewIdsAndTheOldRollDoesNotCountThem() {
        assertEquals(6 + 5 + 4, Genes.EVERY.size());
        assertEquals(6, Genes.ALL.size(), "the six older genes are unchanged");
        BloodlineState rolled = BloodlineState.NONE.toBuilder().magic(MagicGenes.NONE.withRolled(true)).build();
        assertEquals(Genes.MAGIC, Genes.rolled(rolled), "the Rite of Revelation lists the older genes only: the line is always the owner's");
        BloodlineState line = rolled.toBuilder().magic(rolled.magic().withLine(Genes.FAMILY_BENNETT, Set.of())).build();
        assertEquals(Genes.MAGIC, Genes.rolled(line));
        assertTrue(Genes.has(line, Genes.FAMILY_BENNETT) && !Genes.has(line, Genes.FAMILY_PARKER));
    }

    @Test
    void theOwnerSeesTheLineFromTheFirstLoginWhateverTheVisibilityAndNobodyElseEverDoes() {
        BloodlineState s = BloodlineState.NONE.toBuilder().magic(MagicGenes.NONE.withLine(Genes.FAMILY_MIKAELSON, Set.of(Genes.TRAIT_FIRST_BORN))).build();
        for (boolean always : new boolean[] {false, true}) {
            BloodlineState view = Genes.forClient(s, true, always);
            assertEquals(Genes.Knowledge.TRUE, Genes.ofClient(view, Genes.FAMILY_MIKAELSON), "always=" + always);
            assertEquals(Genes.Knowledge.TRUE, Genes.ofClient(view, Genes.TRAIT_FIRST_BORN));
            assertEquals(Genes.Knowledge.FALSE, Genes.ofClient(view, Genes.FAMILY_BENNETT), "a family not carried is the owner's No");
            assertEquals(Genes.Knowledge.FALSE, Genes.ofClient(view, Genes.TRAIT_NECROMANCER));
            assertFalse(view.magic().lineRolled(), "the roll flag never leaves the server");
        }
        BloodlineState notRolled = BloodlineState.NONE.toBuilder().magic(MagicGenes.NONE.withRolled(true)).build();
        assertEquals(Genes.Knowledge.UNKNOWN, Genes.ofClient(Genes.forClient(notRolled, true, true), Genes.FAMILY_BENNETT), "before the roll there is nothing to show");
        assertEquals(MagicGenes.NONE, Genes.forClient(Genes.revealAll(s), false, true).magic(), "nothing of it reaches another player");
    }
}

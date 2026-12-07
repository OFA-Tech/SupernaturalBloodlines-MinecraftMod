package net.ofatech.supernaturalbloodlines.core.rite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import org.junit.jupiter.api.Test;

class RiteKindsTest {
    @Test
    void theRaceAddsTheKindAndKeepsTheSpecies() {
        assertEquals(Set.of(RiteKind.WITCH), RiteKinds.of(Species.WITCH, "mysticism:direwolf", false, false, false), "a wolf race alone is no werewolf (R359)");
        assertEquals(Set.of(RiteKind.WITCH, RiteKind.VAMPIRE), RiteKinds.of(Species.WITCH, "ascension:blood_noble", false, false, false));
        assertEquals(Set.of(RiteKind.VAMPIRE), RiteKinds.of(Species.NONE, "ascension:blood_noble", false, false, false));
        assertEquals(Set.of(RiteKind.HYBRID, RiteKind.WEREWOLF, RiteKind.VAMPIRE), RiteKinds.of(Species.HYBRID, "ascension:elder_bloodfiend", false, false, false));
        assertEquals(Set.of(RiteKind.WITCH), RiteKinds.of(Species.WITCH, "tensura:human", false, false, false), "a plain race adds nothing");
        assertEquals(Set.of(), RiteKinds.of(Species.NONE, "ascension:kitsune", false, false, false), "the kitsune line is not linked");
        assertEquals(Set.of(RiteKind.HUNTER), RiteKinds.of(Species.NONE, "", false, false, true));
    }

    @Test
    void theOldOverloadIsUnchanged() {
        assertEquals(RiteKinds.of(Species.HYBRID, false, true, false), RiteKinds.of(Species.HYBRID, "", false, true, false));
        assertEquals(Set.of(RiteKind.VAMPIRE), RiteKinds.of(Species.NONE, null, true, false, false));
    }

    @Test
    void oneRuleSaysWhoIsAWerewolf() {
        assertTrue(RiteKinds.isWerewolf(Species.NONE, true, false), "a member of the Werewolves faction");
        assertTrue(RiteKinds.isWerewolf(Species.NONE, false, true), "a wolf lineage");
        for (Species s : new Species[] {Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID}) {
            assertTrue(RiteKinds.isWerewolf(s, false, false), s + " is a werewolf by species");
        }
        assertFalse(RiteKinds.isWerewolf(Species.NONE, false, false));
        assertFalse(RiteKinds.isWerewolf(Species.WITCH, false, false));
    }

    @Test
    void theBookAndTheCasterAgree() {
        for (Species s : Species.values()) {
            for (boolean faction : new boolean[] {false, true}) {
                for (boolean lineage : new boolean[] {false, true}) {
                    boolean book = RiteKinds.of(s, false, faction || lineage, false).contains(RiteKind.WEREWOLF);
                    assertEquals(RiteKinds.isWerewolf(s, faction, lineage), book, s + " " + faction + " " + lineage);
                }
            }
        }
    }
    @Test
    void aHumanWithNothingIsNoKind() {
        assertEquals(Set.of(), RiteKinds.of(Species.NONE, false, false, false));
    }

    @Test
    void theFactionsAreKinds() {
        assertEquals(Set.of(RiteKind.VAMPIRE), RiteKinds.of(Species.NONE, true, false, false));
        assertEquals(Set.of(RiteKind.WEREWOLF), RiteKinds.of(Species.NONE, false, true, false));
        assertEquals(Set.of(RiteKind.HUNTER), RiteKinds.of(Species.NONE, false, false, true));
    }

    @Test
    void anOriginalIsAVampireAndAnOriginal() {
        assertEquals(Set.of(RiteKind.ORIGINAL, RiteKind.VAMPIRE), RiteKinds.of(Species.ORIGINAL, false, false, false));
    }

    @Test
    void anOriginalHybridIsEverythingButAWitch() {
        assertEquals(Set.of(RiteKind.ORIGINAL, RiteKind.HYBRID, RiteKind.VAMPIRE, RiteKind.WEREWOLF), RiteKinds.of(Species.ORIGINAL_HYBRID, false, false, false));
    }

    @Test
    void hybridsAndTribridsRunWithTheWolf() {
        assertEquals(Set.of(RiteKind.HYBRID, RiteKind.WEREWOLF), RiteKinds.of(Species.HYBRID, false, false, false));
        assertEquals(Set.of(RiteKind.TRIBRID, RiteKind.HYBRID, RiteKind.WEREWOLF), RiteKinds.of(Species.TRIBRID, false, false, false));
    }

    @Test
    void witchesSiphonersAndHunters() {
        assertEquals(Set.of(RiteKind.WITCH), RiteKinds.of(Species.WITCH, false, false, false));
        assertEquals(Set.of(RiteKind.SIPHONER), RiteKinds.of(Species.SIPHONER, false, false, false));
        assertEquals(Set.of(RiteKind.HUNTER), RiteKinds.of(Species.HUNTER_OF_THE_FIVE, false, false, false));
        assertEquals(Set.of(RiteKind.VAMPIRE, RiteKind.SIPHONER), RiteKinds.of(Species.HERETIC, false, false, false), "a heretic casts the witch-type rites (R610)");
        assertEquals(Set.of(RiteKind.VAMPIRE), RiteKinds.of(Species.AUGUSTINE, false, false, false), "an Augustine is a vampire for the rites");
    }

    @Test
    void aFactionAddsToTheSpecies() {
        Set<RiteKind> kinds = RiteKinds.of(Species.WITCH, true, true, false);
        assertTrue(kinds.containsAll(Set.of(RiteKind.WITCH, RiteKind.VAMPIRE, RiteKind.WEREWOLF)));
        assertFalse(kinds.contains(RiteKind.HUNTER));
    }
}

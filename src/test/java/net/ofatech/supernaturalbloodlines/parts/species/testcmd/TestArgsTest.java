package net.ofatech.supernaturalbloodlines.parts.species.testcmd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState;
import org.junit.jupiter.api.Test;

class TestArgsTest {
    @Test
    void bloodKindsParseAnyCase() {
        assertEquals(BloodKind.COMMON_VAMPIRE, TestArgs.blood("common").orElseThrow().kind());
        assertEquals(BloodKind.ORIGINAL_HYBRID, TestArgs.blood("Original_Hybrid").orElseThrow().kind());
        assertEquals(BloodKind.TRIBRID, TestArgs.blood("TRIBRID").orElseThrow().kind());
        assertTrue(TestArgs.blood("hybrid").orElseThrow().npc() == null);
    }

    @Test
    void anNpcNameIsItsOwnKindAndSource() {
        TestArgs.Blood klaus = TestArgs.blood("klaus").orElseThrow();
        assertEquals(BloodKind.ORIGINAL_HYBRID, klaus.kind());
        assertEquals(NpcOriginal.KLAUS, klaus.npc());
        TestArgs.Blood elijah = TestArgs.blood("ELIJAH").orElseThrow();
        assertEquals(BloodKind.ORIGINAL, elijah.kind());
        assertEquals(NpcOriginal.ELIJAH, elijah.npc());
    }

    @Test
    void unknownBloodIsEmptyAndEverySuggestionParses() {
        assertTrue(TestArgs.blood("potion").isEmpty());
        assertTrue(TestArgs.blood("").isEmpty());
        for (String word : TestArgs.bloodWords()) {
            assertTrue(TestArgs.blood(word).isPresent(), word);
        }
    }

    @Test
    void speciesNamesParseAndKnowTheirMods() {
        assertEquals(TestArgs.Kind.ORIGINAL_HYBRID, TestArgs.kind("original_hybrid").orElseThrow());
        assertEquals(TestArgs.Kind.HUMAN, TestArgs.kind("Human").orElseThrow());
        assertTrue(TestArgs.kind("dragon").isEmpty());
        assertTrue(TestArgs.Kind.HYBRID.needsWerewolves());
        assertTrue(TestArgs.Kind.TRIBRID.needsWerewolves());
        assertTrue(TestArgs.Kind.WEREWOLF.needsWerewolves());
        assertFalse(TestArgs.Kind.ORIGINAL.needsWerewolves());
        assertFalse(TestArgs.Kind.WITCH.needsWerewolves());
    }

    @Test
    void geneSelections() {
        assertEquals(Genes.ALL, TestArgs.genes("all").orElseThrow());
        assertEquals(List.of(Genes.RIPPER), TestArgs.genes("Ripper").orElseThrow());
        assertTrue(TestArgs.genes("vampire").isEmpty());
    }

    @Test
    void ranks() {
        assertEquals(WolfState.Rank.ALPHA, TestArgs.rank("alpha").orElseThrow());
        assertEquals(WolfState.Rank.TRUE_ALPHA, TestArgs.rank("true_alpha").orElseThrow());
        assertEquals(WolfState.Rank.NONE, TestArgs.rank("none").orElseThrow());
        assertTrue(TestArgs.rank("gamma").isEmpty());
    }
}

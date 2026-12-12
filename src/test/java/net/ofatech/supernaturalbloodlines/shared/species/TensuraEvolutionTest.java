package net.ofatech.supernaturalbloodlines.shared.species;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TensuraEvolutionTest {

 @Test
 void recordCopiesRequirementsDefensively() {
 List<TensuraEvolution.RequirementLine> lines = List.of(
 new TensuraEvolution.RequirementLine("EP 11,199/40,000", 0.28f),
 new TensuraEvolution.RequirementLine("Kill 5 monsters", 0.6f)
 );
 TensuraEvolution evo = new TensuraEvolution("Dragonewt", 0.62f, lines);
 assertEquals("Dragonewt", evo.targetName());
 assertEquals(0.62f, evo.progress(), 0.001f);
 assertEquals(2, evo.requirements().size());
 assertEquals("EP 11,199/40,000", evo.requirements().get(0).text());
 assertEquals(0.28f, evo.requirements().get(0).progress(), 0.001f);
 assertThrows(UnsupportedOperationException.class, () -> evo.requirements().add(
 new TensuraEvolution.RequirementLine("extra", 0f)));
 }

 @Test
 void emptyRequirementsListIsAllowed() {
 TensuraEvolution evo = new TensuraEvolution("True Dragon", 1.0f, List.of());
 assertTrue(evo.requirements().isEmpty());
 assertEquals(1.0f, evo.progress(), 0.001f);
 }
}
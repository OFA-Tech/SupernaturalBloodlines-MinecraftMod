package net.ofatech.supernaturalbloodlines.shared.species;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TensuraEvolutionTest {

    @Test
    void recordCopiesRequirementsDefensively() {
        TensuraEvolution evo = new TensuraEvolution("Dragonewt", 0.62f, List.of(new TensuraEvolution.RequirementLine("Requires 40000.0 EP", 0.28f)));
        assertThrows(UnsupportedOperationException.class, () -> evo.requirements().add(new TensuraEvolution.RequirementLine("extra", 0f)));
    }

    @Test
    void overallIsWeightTimesCappedProgressOverOneHundredAsTensuraCountsIt() {
        // TensuraRace.getEvolutionProgress: min(100, sum(weight * min(1, progress))); the weights are shares summing to 100
        assertEquals(0.28f, TensuraEvolution.overall(List.of(100f), List.of(0.28f)), 1e-6f);
        assertEquals(1f, TensuraEvolution.overall(List.of(100f), List.of(3.5f)), 1e-6f, "a requirement over its target counts as done, no more");
        assertEquals(0.65f, TensuraEvolution.overall(List.of(50f, 50f), List.of(1f, 0.3f)), 1e-6f);
        assertEquals(0f, TensuraEvolution.overall(List.of(), List.of()), 1e-6f);
    }

    @Test
    void whatCouldNotBeReadIsMarkedNotGuessed() {
        TensuraEvolution unread = new TensuraEvolution("next evolutions", TensuraEvolution.UNREAD, List.of());
        assertFalse(unread.readable());
        assertFalse(new TensuraEvolution.RequirementLine("requirements", TensuraEvolution.UNREAD).readable());
        assertTrue(new TensuraEvolution.RequirementLine("Requires 40000.0 EP", 0f).readable());
    }
}

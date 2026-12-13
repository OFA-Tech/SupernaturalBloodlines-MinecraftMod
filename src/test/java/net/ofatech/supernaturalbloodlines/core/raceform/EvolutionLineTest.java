package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EvolutionLineTest {
    private static final Map<String, List<String>> GRAPH = Map.of("a", List.of("b", "c"), "b", List.of("d"), "c", List.of("d", "a"), "d", List.of());

    @Test
    void everyBranchIsReachedOnceAndALoopEnds() {
        assertEquals(List.of("a", "b", "c", "d"), EvolutionLine.closure("a", id -> GRAPH.getOrDefault(id, List.of())));
    }

    @Test
    void aRaceThatThrowsHasNoNext() {
        assertEquals(List.of("a", "b"), EvolutionLine.closure("a", id -> {
            if (id.equals("b")) {
                throw new IllegalStateException("needs an entity");
            }
            return List.of("b");
        }));
    }

    @Test
    void racesMergedIntoAnyOfThemJoinAfterThem() {
        assertEquals(List.of("a", "b", "x"), EvolutionLine.tree("a", id -> id.equals("a") ? List.of("b") : List.of(), Map.of("x", "b", "y", "zzz")));
    }

    @Test
    void aMergedLineReachesUpToItsFirstStagesAndDownEveryBranch() {
        // lizard -> newt -> {true_newt, true_noid}; noid (merged into newt) -> true_noid; elf alone
        Map<String, List<String>> g = Map.of("lizard", List.of("newt"), "newt", List.of("true_newt", "true_noid"), "true_newt", List.of("divine"),
                "noid", List.of("true_noid"), "elf", List.of("high_elf"));
        var lines = EvolutionLine.mergedLines(g.keySet(), id -> g.getOrDefault(id, List.of()), List.of(java.util.Set.of("noid", "newt")), id -> false);
        assertEquals(java.util.Set.of("lizard", "newt", "true_newt", "true_noid", "divine", "noid"), lines.get(0));
        assertEquals(java.util.Set.of("true_newt", "divine", "lizard", "newt", "true_noid", "noid"),
                java.util.Set.copyOf(EvolutionLine.tree("true_newt", id -> g.getOrDefault(id, List.of()), Map.of("noid", "newt"), lines)));
        assertEquals(List.of("elf", "high_elf"), EvolutionLine.tree("elf", id -> g.getOrDefault(id, List.of()), Map.of("noid", "newt"), lines));
    }

    @Test
    void linesThatShareOnlyARootDoNotShare() {
        // root -> {a, b}; a -> a2; b -> b2; x (merged into a) -> x2. The line of {a, x} takes root above it, never root's other branch b.
        Map<String, List<String>> g = Map.of("root", List.of("a", "b"), "a", List.of("a2"), "b", List.of("b2"), "x", List.of("x2"));
        var lines = EvolutionLine.mergedLines(g.keySet(), id -> g.getOrDefault(id, List.of()), List.of(java.util.Set.of("a", "x")), id -> false);
        assertEquals(java.util.Set.of("root", "a", "a2", "x", "x2"), lines.get(0));
        assertEquals(List.of("b", "b2"), EvolutionLine.tree("b", id -> g.getOrDefault(id, List.of()), Map.of("x", "a"), lines));
    }

    @Test
    void theWalkUpStopsAtAFirstStage() {
        // wight -> human -> vampire; ghoul -> vampire; human is a start race, so the line of {ghoul, vampire} does not climb past it to wight
        Map<String, List<String>> g = Map.of("wight", List.of("human", "wight_king"), "human", List.of("vampire", "saint"), "ghoul", List.of("vampire"));
        var lines = EvolutionLine.mergedLines(g.keySet(), id -> g.getOrDefault(id, List.of()), List.of(java.util.Set.of("ghoul", "vampire")),
                java.util.Set.of("wight", "human", "ghoul")::contains);
        assertEquals(java.util.Set.of("human", "ghoul", "vampire"), lines.get(0));
    }
}

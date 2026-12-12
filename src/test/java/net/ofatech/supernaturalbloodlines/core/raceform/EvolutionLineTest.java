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
}

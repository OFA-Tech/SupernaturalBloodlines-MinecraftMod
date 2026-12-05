package net.ofatech.supernaturalbloodlines.core.race;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.race.HumanLikeSet.Inputs;
import net.ofatech.supernaturalbloodlines.core.race.HumanLikeSet.Result;
import net.ofatech.supernaturalbloodlines.core.race.HumanLikeSet.Source;
import org.junit.jupiter.api.Test;

class HumanLikeSetTest {
    private static final Set<String> TAG = Set.of("t:human", "t:elf");
    private static final Map<String, List<String>> GRAPH = Map.of(
            "t:human", List.of("t:enlightened", "t:vampire"),
            "t:enlightened", List.of("t:saint"),
            "t:elf", List.of("t:elf_saint"),
            "t:saint", List.of("t:divine"));
    private static final Set<String> FALLBACK = Set.of("t:human", "t:elf", "t:fallback_only");

    private static Inputs base() {
        return new Inputs(true, TAG, id -> GRAPH.getOrDefault(id, List.of()), id -> id.equals("t:vampire") || id.equals("t:ghoul"), FALLBACK,
                Set.of("ours:apex"), Set.of(), Set.of(), Set.of(), Set.of());
    }

    @Test
    void theTagIsTheBase() {
        assertTrue(HumanLikeSet.compute(base()).ids().containsAll(TAG));
    }

    @Test
    void theClosureAddsTheEvolvedRaces() {
        Set<String> ids = HumanLikeSet.compute(base()).ids();
        assertTrue(ids.containsAll(Set.of("t:enlightened", "t:saint", "t:divine", "t:elf_saint")), ids.toString());
    }

    @Test
    void theClosureNeverEntersAnExcludedRace() {
        assertFalse(HumanLikeSet.compute(base()).ids().contains("t:vampire"));
    }

    @Test
    void theClosureDoesNotWalkThroughAnExcludedRace() {
        Map<String, List<String>> g = Map.of("t:human", List.of("t:vampire"), "t:vampire", List.of("t:beyond"));
        Inputs in = new Inputs(true, TAG, id -> g.getOrDefault(id, List.of()), "t:vampire"::equals, FALLBACK, Set.of(), Set.of(), Set.of(), Set.of(), Set.of());
        assertFalse(HumanLikeSet.compute(in).ids().contains("t:beyond"));
    }

    @Test
    void aCycleEnds() {
        Map<String, List<String>> g = Map.of("t:human", List.of("t:a"), "t:a", List.of("t:b"), "t:b", List.of("t:human", "t:a"));
        Inputs in = new Inputs(true, TAG, id -> g.getOrDefault(id, List.of()), id -> false, FALLBACK, Set.of(), Set.of(), Set.of(), Set.of(), Set.of());
        assertEquals(Set.of("t:human", "t:elf", "t:a", "t:b"), HumanLikeSet.compute(in).ids());
    }

    @Test
    void aThrowingBranchIsSkippedAndRecorded() {
        Inputs in = new Inputs(true, TAG, id -> {
            if (id.equals("t:human")) {
                throw new IllegalStateException("boom");
            }
            return GRAPH.getOrDefault(id, List.of());
        }, id -> false, FALLBACK, Set.of(), Set.of(), Set.of(), Set.of(), Set.of());
        Result r = HumanLikeSet.compute(in);
        assertTrue(r.ids().contains("t:elf_saint"), "the other branch is still walked");
        assertFalse(r.ids().contains("t:enlightened"));
        assertEquals(List.of("t:human"), r.skipped());
    }

    @Test
    void oursAreAddedOnTop() {
        Result r = HumanLikeSet.compute(base());
        assertTrue(r.ids().contains("ours:apex"));
        assertEquals(Source.OURS, r.why().get("ours:apex"));
    }

    @Test
    void configRemoveAndAddApplyInOrder() {
        Inputs in = new Inputs(true, TAG, id -> List.of(), id -> false, FALLBACK, Set.of(), Set.of("t:slime"), Set.of("t:elf"), Set.of(), Set.of());
        Result r = HumanLikeSet.compute(in);
        assertTrue(r.ids().contains("t:slime"));
        assertFalse(r.ids().contains("t:elf"));
        assertEquals(Source.CONFIG_ADDED, r.why().get("t:slime"));
    }

    @Test
    void worldEditsApplyAfterConfig() {
        // config removes elf, the world adds it back; config adds slime, the world removes it
        Inputs in = new Inputs(true, TAG, id -> List.of(), id -> false, FALLBACK, Set.of(), Set.of("t:slime"), Set.of("t:elf"), Set.of("t:elf"), Set.of("t:slime"));
        Set<String> ids = HumanLikeSet.compute(in).ids();
        assertTrue(ids.contains("t:elf"));
        assertFalse(ids.contains("t:slime"));
        assertEquals(Source.WORLD_ADDED, HumanLikeSet.compute(in).why().get("t:elf"));
    }

    @Test
    void anAddedRaceThatIsRemovedIsGone() {
        Inputs in = new Inputs(true, TAG, id -> List.of(), id -> false, FALLBACK, Set.of(), Set.of("t:slime"), Set.of("t:slime"), Set.of(), Set.of());
        assertTrue(HumanLikeSet.compute(in).ids().contains("t:slime"), "the config adds after it removes");
        Inputs world = new Inputs(true, TAG, id -> List.of(), id -> false, FALLBACK, Set.of(), Set.of("t:slime"), Set.of(), Set.of(), Set.of("t:slime"));
        assertFalse(HumanLikeSet.compute(world).ids().contains("t:slime"));
    }

    @Test
    void dynamicOffUsesTheFallback() {
        Inputs in = new Inputs(false, TAG, id -> GRAPH.getOrDefault(id, List.of()), id -> false, FALLBACK, Set.of(), Set.of(), Set.of(), Set.of(), Set.of());
        Result r = HumanLikeSet.compute(in);
        assertEquals(FALLBACK, r.ids());
        assertEquals(Source.FALLBACK, r.why().get("t:fallback_only"));
    }

    @Test
    void anEmptyTagFallsBack() {
        Inputs in = new Inputs(true, Set.of(), id -> List.of(), id -> false, FALLBACK, Set.of(), Set.of(), Set.of(), Set.of(), Set.of());
        assertEquals(FALLBACK, HumanLikeSet.compute(in).ids());
    }

    @Test
    void theResultNamesEachSource() {
        Result r = HumanLikeSet.compute(base());
        assertEquals(Source.TENSURA_TAG, r.why().get("t:human"));
        assertEquals(Source.EVOLUTION, r.why().get("t:saint"));
        assertEquals(r.ids(), r.why().keySet());
    }

    @Test
    void aSetMadeEmptyByEditsIsAllowed() {
        Inputs in = new Inputs(true, TAG, id -> List.of(), id -> false, FALLBACK, Set.of(), Set.of(), Set.of("t:human", "t:elf"), Set.of(), Set.of());
        assertTrue(HumanLikeSet.compute(in).ids().isEmpty());
    }
}

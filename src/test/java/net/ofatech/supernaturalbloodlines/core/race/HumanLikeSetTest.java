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

    // ---- the reach walk (R361): a race is human-like when one ahead of it on its evolution line is ----

    private static final Set<String> ALL = Set.of("t:human", "t:elf", "t:lizard", "t:dragonewt", "t:true_dragonewt", "t:ogre", "t:kijin", "t:slime", "t:greater_slime",
            "t:vampire", "t:ghoul", "t:wight");
    private static final Map<String, List<String>> LINE = Map.of(
            "t:lizard", List.of("t:dragonewt"),
            "t:dragonewt", List.of("t:true_dragonewt"),
            "t:ogre", List.of("t:kijin"),
            "t:slime", List.of("t:greater_slime"),
            "t:ghoul", List.of("t:vampire"),
            "t:wight", List.of("t:human"));

    private static Inputs inputs(Set<String> cfgAdd, Set<String> cfgRemove, Set<String> worldAdd, Set<String> worldRemove) {
        return new Inputs(true, TAG, id -> List.of(), id -> id.equals("t:vampire") || id.equals("t:ghoul") || id.equals("t:wight"), FALLBACK, Set.of(),
                cfgAdd, cfgRemove, worldAdd, worldRemove);
    }

    private static Set<String> reach(Inputs in, Map<String, List<String>> line, Set<String> all, Set<String> seeds) {
        return HumanLikeSet.byEvolution(HumanLikeSet.compute(in), in, all, seeds, id -> line.getOrDefault(id, List.of())).ids();
    }

    @Test
    void aRaceWhoseLineReachesASeedIsHumanLike() {
        Set<String> ids = reach(inputs(Set.of(), Set.of(), Set.of(), Set.of()), LINE, ALL, Set.of("t:dragonewt", "t:kijin"));
        assertTrue(ids.containsAll(Set.of("t:lizard", "t:dragonewt", "t:ogre", "t:kijin")), ids.toString());
        assertFalse(ids.contains("t:true_dragonewt"), "what a seed evolves into is not a seed");
        assertFalse(ids.contains("t:slime"), "a line that never reaches one stays out");
        assertFalse(ids.contains("t:greater_slime"));
    }

    @Test
    void aRaceThatReachesTheTagIsHumanLikeWithNoSeedAtAll() {
        Map<String, List<String>> line = Map.of("t:lizard", List.of("t:elf"));
        Set<String> ids = reach(inputs(Set.of(), Set.of(), Set.of(), Set.of()), line, ALL, Set.of());
        assertTrue(ids.contains("t:lizard"));
    }

    @Test
    void theWalkSeesEveryStepOfALongLine() {
        Map<String, List<String>> line = new java.util.HashMap<>();
        Set<String> all = new java.util.HashSet<>(ALL);
        for (int i = 0; i < 5000; i++) {
            line.put("t:step" + i, List.of("t:step" + (i + 1)));
            all.add("t:step" + i);
        }
        line.put("t:step5000", List.of("t:elf"));
        all.add("t:step5000");
        Set<String> ids = reach(inputs(Set.of(), Set.of(), Set.of(), Set.of()), line, all, Set.of());
        assertTrue(ids.contains("t:step0") && ids.contains("t:step4999"));
    }

    @Test
    void aCycleInTheLineEndsAndStillCountsWhenItLeadsOut() {
        Map<String, List<String>> line = Map.of("t:a", List.of("t:b"), "t:b", List.of("t:a", "t:elf"), "t:c", List.of("t:d"), "t:d", List.of("t:c"));
        Set<String> all = Set.of("t:a", "t:b", "t:c", "t:d", "t:elf", "t:human");
        Set<String> ids = reach(inputs(Set.of(), Set.of(), Set.of(), Set.of()), line, all, Set.of());
        assertTrue(ids.contains("t:a") && ids.contains("t:b"));
        assertFalse(ids.contains("t:c") || ids.contains("t:d"), "a cycle that never leaves is not human-like");
    }

    @Test
    void aMergedRedirectIsFollowedBecauseTheLineIsTheRedirectedOne() {
        // t:old was merged into t:dragonewt: the evolution list of t:lizard names the kept stage, and the hidden stage still leads on
        Map<String, List<String>> line = Map.of("t:lizard", List.of("t:dragonewt"), "t:old", List.of("t:dragonewt"));
        Set<String> all = new java.util.HashSet<>(ALL);
        all.add("t:old");
        Set<String> ids = reach(inputs(Set.of(), Set.of(), Set.of(), Set.of()), line, all, Set.of("t:dragonewt"));
        assertTrue(ids.contains("t:lizard") && ids.contains("t:old"));
    }

    @Test
    void anExcludedRaceIsNeverEnteredNorWalkedThrough() {
        Map<String, List<String>> line = Map.of("t:ghoul", List.of("t:elf"), "t:slime", List.of("t:ghoul"));
        Set<String> ids = reach(inputs(Set.of(), Set.of(), Set.of(), Set.of()), line, ALL, Set.of());
        assertFalse(ids.contains("t:ghoul"), "an excluded race is not made human-like by what it evolves into");
        assertFalse(ids.contains("t:slime"), "a line that only reaches a human-like race through an excluded one does not count");
        assertFalse(ids.contains("t:wight"));
    }

    @Test
    void aWorldRemovalOverridesTheReach() {
        Set<String> ids = reach(inputs(Set.of(), Set.of(), Set.of(), Set.of("t:lizard", "t:ogre")), LINE, ALL, Set.of("t:dragonewt", "t:kijin"));
        assertFalse(ids.contains("t:lizard") || ids.contains("t:ogre"), "a removed race is not human-like though it reaches one");
        assertTrue(ids.contains("t:dragonewt") && ids.contains("t:kijin"));
    }

    @Test
    void aConfigRemovalOverridesTheReachToo() {
        Set<String> ids = reach(inputs(Set.of(), Set.of("t:lizard"), Set.of(), Set.of()), LINE, ALL, Set.of("t:dragonewt"));
        assertFalse(ids.contains("t:lizard"));
    }

    @Test
    void aRemovedStepIsStillWalkedThroughButNoLongerCounts() {
        Map<String, List<String>> line = Map.of("t:slime", List.of("t:greater_slime"), "t:greater_slime", List.of("t:elf"));
        Set<String> ids = reach(inputs(Set.of(), Set.of(), Set.of(), Set.of("t:greater_slime")), line, ALL, Set.of());
        assertFalse(ids.contains("t:greater_slime"));
        assertTrue(ids.contains("t:slime"), "the line still goes through the removed step");
    }

    @Test
    void anAddedRaceIsStillAddedAndRemovedWinsOnlyWhenItComesLast() {
        Set<String> ids = reach(inputs(Set.of("t:slime"), Set.of(), Set.of(), Set.of()), LINE, ALL, Set.of());
        assertTrue(ids.contains("t:slime"));
        Set<String> readded = reach(inputs(Set.of(), Set.of("t:lizard"), Set.of("t:lizard"), Set.of()), LINE, ALL, Set.of("t:dragonewt"));
        assertTrue(readded.contains("t:lizard"), "a world add comes after the config's removal");
    }

    @Test
    void aSeedIsHumanLikeButWhatItEvolvesIntoIsNotTakenIn() {
        Map<String, List<String>> line = Map.of("t:dragonewt", List.of("t:true_dragonewt"));
        Result r = HumanLikeSet.byEvolution(HumanLikeSet.compute(inputs(Set.of(), Set.of(), Set.of(), Set.of())),
                inputs(Set.of(), Set.of(), Set.of(), Set.of()), ALL, Set.of("t:dragonewt"), id -> line.getOrDefault(id, List.of()));
        assertEquals(Source.EVOLUTION_SEED, r.why().get("t:dragonewt"));
        assertFalse(r.ids().contains("t:true_dragonewt"), "a dragonewt evolves into dragons: only the listed races are seeds");
    }

    @Test
    void aSeedThatIsNotARegisteredRaceIsIgnored() {
        Result r = HumanLikeSet.byEvolution(HumanLikeSet.compute(inputs(Set.of(), Set.of(), Set.of(), Set.of())),
                inputs(Set.of(), Set.of(), Set.of(), Set.of()), ALL, Set.of("t:nowhere"), id -> List.of());
        assertFalse(r.ids().contains("t:nowhere"));
    }

    @Test
    void theReachNamesItsSourceAndKeepsTheOldOnes() {
        Result r = HumanLikeSet.byEvolution(HumanLikeSet.compute(base()), base(), ALL, Set.of("t:dragonewt"), id -> LINE.getOrDefault(id, List.of()));
        assertEquals(Source.REACHES, r.why().get("t:lizard"));
        assertEquals(Source.TENSURA_TAG, r.why().get("t:human"));
        assertEquals(r.ids(), r.why().keySet());
    }

    @Test
    void aThrowingRaceIsSkippedAndRecordedNotFatal() {
        Result strict = HumanLikeSet.compute(inputs(Set.of(), Set.of(), Set.of(), Set.of()));
        Result r = HumanLikeSet.byEvolution(strict, inputs(Set.of(), Set.of(), Set.of(), Set.of()), ALL, Set.of("t:dragonewt"), id -> {
            if (id.equals("t:slime")) {
                throw new IllegalStateException("boom");
            }
            return LINE.getOrDefault(id, List.of());
        });
        assertTrue(r.ids().contains("t:lizard"));
        assertTrue(r.skipped().contains("t:slime"));
    }

    @Test
    void theStrictResultIsNotChangedByTheReach() {
        Inputs in = inputs(Set.of(), Set.of(), Set.of(), Set.of());
        Result strict = HumanLikeSet.compute(in);
        Set<String> before = Set.copyOf(strict.ids());
        HumanLikeSet.byEvolution(strict, in, ALL, Set.of("t:dragonewt"), id -> LINE.getOrDefault(id, List.of()));
        assertEquals(before, strict.ids());
    }

    @Test
    void aSetMadeEmptyByEditsIsAllowed() {
        Inputs in = new Inputs(true, TAG, id -> List.of(), id -> false, FALLBACK, Set.of(), Set.of(), Set.of("t:human", "t:elf"), Set.of(), Set.of());
        assertTrue(HumanLikeSet.compute(in).ids().isEmpty());
    }
}

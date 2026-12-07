package net.ofatech.supernaturalbloodlines.core.skillmap;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/** R562: a child is buyable when the only parents it misses are locked; points and either-or still count. */
class ParentSkipTest {
    private static final Predicate<String> LOCKED = id -> id.startsWith("lock:");
    private static final Predicate<String> OWNED = id -> Set.of("own:x").contains(id);

    private static String adjust(String result, List<List<String>> ancestors, List<String> node, int left, int cost) {
        return ParentSkip.adjust(result, ancestors, OWNED, LOCKED, node, "child", left, cost);
    }

    @Test
    void thePathRunsFromTheRootToTheNodeThatHoldsTheSkill() {
        ShapeNode leaf = new ShapeNode("c", List.of("x", "y"), List.of());
        ShapeNode mid = new ShapeNode("b", List.of("m"), List.of(leaf));
        ShapeNode other = new ShapeNode("o", List.of("z"), List.of());
        ShapeNode root = new ShapeNode("a", List.of("r"), List.of(other, mid));
        assertEquals(List.of(root, mid, leaf), ParentSkip.pathTo(root, "y"));
        assertEquals(List.of(root), ParentSkip.pathTo(root, "r"));
        assertEquals(List.of(), ParentSkip.pathTo(root, "nope"));
    }

    @Test
    void aLockedParentDoesNotBlockItsChild() {
        assertEquals("OK", adjust("PARENT_NOT_ENABLED", List.of(List.of("lock:a")), List.of("child"), 5, 2));
    }

    @Test
    void aWholeChainOfLockedNodesIsSkipped() {
        assertEquals("OK", adjust("PARENT_NOT_ENABLED", List.of(List.of("lock:a"), List.of("lock:b", "lock:c"), List.of("lock:d")), List.of("child"), 5, 2));
    }

    @Test
    void aMissingUnlockedParentStillBlocks() {
        assertEquals("PARENT_NOT_ENABLED", adjust("PARENT_NOT_ENABLED", List.of(List.of("free:a")), List.of("child"), 5, 2));
        assertEquals("PARENT_NOT_ENABLED", adjust("PARENT_NOT_ENABLED", List.of(List.of("lock:a"), List.of("free:b")), List.of("child"), 5, 2));
    }

    @Test
    void anEitherOrParentWithOneFreeSkillIsNotSkippable() {
        assertEquals("PARENT_NOT_ENABLED", adjust("PARENT_NOT_ENABLED", List.of(List.of("lock:a", "free:b")), List.of("child"), 5, 2));
    }

    @Test
    void anOwnedAncestorEndsTheWalk() {
        assertEquals("OK", adjust("PARENT_NOT_ENABLED", List.of(List.of("lock:a"), List.of("own:x", "free:y"), List.of("free:z")), List.of("child"), 5, 2));
    }

    @Test
    void pointsAndTheEitherOrPartnerAreStillChecked() {
        assertEquals("NO_POINTS", adjust("PARENT_NOT_ENABLED", List.of(List.of("lock:a")), List.of("child"), 1, 2));
        assertEquals("OTHER_NODE_SKILL", adjust("PARENT_NOT_ENABLED", List.of(List.of("lock:a")), List.of("child", "own:x"), 5, 2));
        assertEquals("OK", adjust("PARENT_NOT_ENABLED", List.of(List.of("lock:a")), List.of("child", "free:partner"), 2, 2));
    }

    @Test
    void anyOtherAnswerOfTheModIsKeptAndNoChainMeansNothingIsKnown() {
        assertEquals("OK", adjust("OK", List.of(List.of("lock:a")), List.of("child"), 5, 2));
        assertEquals("ALREADY_ENABLED", adjust("ALREADY_ENABLED", List.of(List.of("lock:a")), List.of("child"), 5, 2));
        assertEquals("LOCKED_BY_OTHER_NODE", adjust("LOCKED_BY_OTHER_NODE", List.of(List.of("lock:a")), List.of("child"), 5, 2));
        assertEquals("PARENT_NOT_ENABLED", adjust("PARENT_NOT_ENABLED", List.of(), List.of("child"), 5, 2));
    }
}

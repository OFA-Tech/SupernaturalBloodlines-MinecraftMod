package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegionLayoutTest {
    static void assertNoOverlap(Map<String, Point> pts) {
        List<Map.Entry<String, Point>> l = new ArrayList<>(pts.entrySet());
        for (int i = 0; i < l.size(); i++) {
            for (int j = i + 1; j < l.size(); j++) {
                Point a = l.get(i).getValue(), b = l.get(j).getValue();
                double d = Math.hypot(a.x() - b.x(), a.y() - b.y());
                assertTrue(d >= 0.999, l.get(i).getKey() + " and " + l.get(j).getKey() + " are " + d + " slots apart");
            }
        }
    }

    @Test
    void everySkillOfEveryRealTreeIsPlacedOnceWithoutOverlap() {
        for (String name : java.util.stream.Stream.concat(Fixtures.LEVELS.stream(), Fixtures.LORDS.stream()).toList()) {
            ShapeNode shape = Fixtures.shape(name);
            List<String> skills = new ArrayList<>();
            Fixtures.skills(shape, skills);
            for (Dir d : Dir.values()) {
                Map<String, Point> p = RegionLayout.place(shape, d);
                assertEquals(new HashSet<>(skills), p.keySet(), name);
                assertEquals(skills.size(), p.size(), name);
                assertNoOverlap(p);
            }
        }
    }

    @Test
    void childrenSitOneDepthStepBeyondTheirParentAndEitherOrPairsAreOneSlotApart() {
        ShapeNode shape = Fixtures.shape("vampire_level");
        Map<String, Point> p = RegionLayout.place(shape, Dir.LEFT);
        check(shape, p);
    }

    private static void check(ShapeNode n, Map<String, Point> p) {
        if (n.skills().size() == 2) {
            assertEquals(1.0, Math.abs(p.get(n.skills().get(0)).y() - p.get(n.skills().get(1)).y()), 1e-9, n.id());
        }
        for (ShapeNode c : n.children()) {
            assertEquals(RegionLayout.DEPTH_STEP, p.get(n.skills().get(0)).x() - p.get(c.skills().get(0)).x(), 1e-9, c.id());
            check(c, p);
        }
    }

    @Test
    void sameShapeSameLayout() {
        ShapeNode s = Fixtures.shape("werewolf_level");
        assertEquals(RegionLayout.place(s, Dir.RIGHT), RegionLayout.place(s, Dir.RIGHT));
    }

    @Test
    void theDownArmGrowsDownAndTheRightArmRight() {
        ShapeNode s = new ShapeNode("r", List.of("a"), List.of(new ShapeNode("c", List.of("b"), List.of())));
        assertTrue(RegionLayout.place(s, Dir.DOWN).get("b").y() > 0);
        assertTrue(RegionLayout.place(s, Dir.RIGHT).get("b").x() > 0);
        assertTrue(RegionLayout.place(s, Dir.LEFT).get("b").x() < 0);
    }

    @Test
    void aDuplicateNodeOrSkillIsRejectedWithOneLine() {
        ShapeNode leaf = new ShapeNode("x", List.of("a"), List.of());
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> RegionLayout.place(new ShapeNode("r", List.of("r1"), List.of(leaf, leaf)), Dir.LEFT));
        assertTrue(!e.getMessage().contains("\n"));
        assertThrows(IllegalArgumentException.class,
                () -> RegionLayout.place(new ShapeNode("r", List.of("a"), List.of(new ShapeNode("y", List.of("a"), List.of()))), Dir.LEFT));
    }

    @Test
    void anEmptyOrNullShapeIsEmpty() {
        assertTrue(RegionLayout.place(null, Dir.LEFT).isEmpty());
        assertTrue(RegionLayout.place(new ShapeNode("r", List.of(), List.of()), Dir.LEFT).isEmpty());
    }
}

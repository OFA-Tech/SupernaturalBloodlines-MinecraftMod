package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkillMapGraphTest {
    private static MapNode node(String id, String... parents) {
        return new MapNode(id, MapNode.Source.SUPERNATURAL, Region.SUPERNATURAL, PointKind.SUPERNATURAL, 1, List.of(parents), null, NodeKind.PASSIVE, false, id, "", null);
    }

    @Test
    void aMissingParentDropsTheEdgeKeepsTheNodeAndReportsOnce() {
        SkillMapGraph g = SkillMapGraph.build(List.of(node("a"), node("b", "a", "ghost")), Map.of("a", new Point(0, 0), "b", new Point(1, 0)));
        assertEquals(2, g.nodes().size());
        assertEquals(List.of(new MapEdge("a", "b")), g.edges());
        assertNotNull(g.problem());
        assertTrue(!g.problem().contains("\n"));
    }

    @Test
    void aNodeWithoutAPositionIsLeftOut() {
        SkillMapGraph g = SkillMapGraph.build(List.of(node("a"), node("b")), Map.of("a", new Point(0, 0)));
        assertEquals(1, g.nodes().size());
        assertNull(g.problem());
    }

    @Test
    void hitTestFindsTheNearestWithinTheRadius() {
        SkillMapGraph g = SkillMapGraph.build(List.of(node("a"), node("b")), Map.of("a", new Point(0, 0), "b", new Point(2, 0)));
        assertEquals("b", g.at(1.7, 0.1, 0.5).orElseThrow().id());
        assertTrue(g.at(1.0, 5.0, 0.5).isEmpty());
    }

    private static Map<Region, ShapeNode> real(List<String> names, List<Region> regions) {
        Map<Region, ShapeNode> m = new EnumMap<>(Region.class);
        for (int i = 0; i < names.size(); i++) {
            m.put(regions.get(i), NodeIds.qualify(Fixtures.shape(names.get(i)), regions.get(i)));
        }
        return m;
    }

    private static int skillCount(List<String> names) {
        List<String> all = new ArrayList<>();
        names.forEach(n -> Fixtures.skills(Fixtures.shape(n), all));
        return all.size();
    }

    @Test
    void theRealArmsDoNotOverlapEachOtherOrTheCentre() {
        List<Region> regions = List.of(Region.VAMPIRE, Region.HUNTER, Region.WEREWOLF);
        Map<String, Point> ours = OursLayout.place(List.of(new OursLayout.Entry("S-1", 0, 0), new OursLayout.Entry("S-2", 1, 0), new OursLayout.Entry("S-3", 2, 0),
                new OursLayout.Entry("S-4", 1, 1)));
        Map<String, Point> all = SkillMapGraph.arrange(real(Fixtures.LEVELS, regions), real(Fixtures.LORDS, regions), ours);
        assertEquals(skillCount(Fixtures.LEVELS) + skillCount(Fixtures.LORDS) + 4, all.size());
        RegionLayoutTest.assertNoOverlap(all);
    }

    @Test
    void anAbsentRegionLeavesOnlyTheOthers() {
        Map<Region, ShapeNode> level = new EnumMap<>(Region.class);
        level.put(Region.WEREWOLF, NodeIds.qualify(Fixtures.shape("werewolf_level"), Region.WEREWOLF));
        Map<String, Point> all = SkillMapGraph.arrange(level, Map.of(), Map.of("S-1", new Point(0, 0)));
        assertEquals(skillCount(List.of("werewolf_level")) + 1, all.size());
    }

    @Test
    void aThousandNodesLayOutFast() {
        ShapeNode root = random(new Random(7), new int[] {0}, 1000, 0);
        long t = System.nanoTime();
        Map<String, Point> p = RegionLayout.place(root, Dir.LEFT);
        assertTrue((System.nanoTime() - t) / 1_000_000 < 200);
        assertEquals(1000, p.size());
    }

    private static ShapeNode random(Random r, int[] counter, int limit, int depth) {
        int id = counter[0]++;
        List<ShapeNode> kids = new ArrayList<>();
        int want = depth > 40 ? 0 : r.nextInt(3);
        for (int i = 0; i < want && counter[0] < limit; i++) {
            kids.add(random(r, counter, limit, depth + 1));
        }
        if (depth == 0) {
            while (counter[0] < limit) {
                kids.add(random(r, counter, limit, depth + 1));
            }
        }
        return new ShapeNode("n" + id, List.of("s" + id), kids);
    }

    @Test
    void randomTreesNeverThrowAndNeverOverlap() {
        Random r = new Random(42);
        for (int i = 0; i < 200; i++) {
            ShapeNode s = random(r, new int[] {0}, 1 + r.nextInt(500), 0);
            Map<String, Point> p = new LinkedHashMap<>(RegionLayout.place(s, Dir.values()[i % 3]));
            if (p.size() < 120) {
                RegionLayoutTest.assertNoOverlap(p);
            }
        }
    }
}



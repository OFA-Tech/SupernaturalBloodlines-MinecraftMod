package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConstellationTest {
    static Map<Region, ShapeNode> real(List<String> names, List<Region> regions) {
        Map<Region, ShapeNode> m = new EnumMap<>(Region.class);
        for (int i = 0; i < names.size(); i++) {
            m.put(regions.get(i), NodeIds.qualify(Fixtures.shape(names.get(i)), regions.get(i)));
        }
        return m;
    }

    static final List<Region> ARMS = List.of(Region.VAMPIRE, Region.HUNTER, Region.WEREWOLF);

    private static Map<String, Point> ring(int n) {
        List<OursLayout.Entry> l = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            l.add(new OursLayout.Entry("S-" + i, i, 0));
        }
        return OursLayout.place(l);
    }

    @Test
    void everyArmGrowsOutwardFromTheRingOnItsOwnSideWithoutTouchingAnything() {
        Map<String, Point> ours = ring(9);
        Map<String, Point> all = Constellation.arrange(real(Fixtures.LEVELS, ARMS), real(Fixtures.LORDS, ARMS), ours);
        RegionLayoutTest.assertNoOverlap(all);
        for (var e : all.entrySet()) {
            if (e.getKey().endsWith("#vampire")) {
                assertTrue(e.getValue().x() < 0, e.getKey() + " is on the left");
            } else if (e.getKey().endsWith("#werewolf")) {
                assertTrue(e.getValue().x() > 0, e.getKey() + " is on the right");
            } else if (e.getKey().endsWith("#hunter")) {
                assertTrue(e.getValue().y() > 0, e.getKey() + " is below");
            }
        }
    }

    @Test
    void theGapBetweenTheRingAndAnArmIsShortAndTheWholeMapIsCompact() {
        Map<String, Point> ours = ring(9);
        double ringOuter = OursLayout.outerRadius(ours.values());
        Map<String, Point> all = Constellation.arrange(real(Fixtures.LEVELS, ARMS), real(Fixtures.LORDS, ARMS), ours);
        for (Region r : ARMS) {
            String tag = "#" + r.name().toLowerCase(java.util.Locale.ROOT);
            double nearest = all.entrySet().stream().filter(e -> e.getKey().endsWith(tag)).mapToDouble(e -> Math.hypot(e.getValue().x(), e.getValue().y())).min().orElseThrow();
            assertTrue(nearest <= ringOuter + Constellation.GAP + 3, r + " starts " + (nearest - ringOuter) + " slots past the ring");
        }
        double minX = all.values().stream().mapToDouble(Point::x).min().orElse(0), maxX = all.values().stream().mapToDouble(Point::x).max().orElse(0);
        double minY = all.values().stream().mapToDouble(Point::y).min().orElse(0), maxY = all.values().stream().mapToDouble(Point::y).max().orElse(0);
        System.out.printf("constellation %.1f x %.1f slots, %d nodes%n", maxX - minX, maxY - minY, all.size());
        assertTrue(maxX - minX < 90 && maxY - minY < 90, "the whole map is one compact constellation");
    }

    @Test
    void aLordTreeSitsPastTheFarEndOfItsLevelTree() {
        Map<String, Point> all = Constellation.arrange(real(Fixtures.LEVELS, ARMS), real(Fixtures.LORDS, ARMS), ring(5));
        String root = NodeIds.foreign("vampirism:vampire_lord", Region.VAMPIRE);
        double lordR = Math.hypot(all.get(root).x(), all.get(root).y());
        List<String> levelSkills = new ArrayList<>();
        Fixtures.skills(Fixtures.shape("vampire_level"), levelSkills);
        double levelFar = levelSkills.stream().mapToDouble(s -> {
            Point p = all.get(NodeIds.foreign(s, Region.VAMPIRE));
            return Math.hypot(p.x(), p.y());
        }).max().orElse(0);
        assertTrue(lordR > levelFar - 1e-9, "lord root " + lordR + " vs level far end " + levelFar);
    }

    @Test
    void oneArmAloneAndNoArmsAtAll() {
        Map<Region, ShapeNode> level = new EnumMap<>(Region.class);
        level.put(Region.WEREWOLF, NodeIds.qualify(Fixtures.shape("werewolf_level"), Region.WEREWOLF));
        Map<String, Point> all = Constellation.arrange(level, Map.of(), ring(4));
        RegionLayoutTest.assertNoOverlap(all);
        assertEquals(4, Constellation.arrange(Map.of(), Map.of(), ring(4)).size());
    }

    /** No two discs closer than a disc and a margin: 34 px discs + 4 px = 38 px, and the layout keeps 78 px (MIN_DIST slots) so an "or" mark fits between a pair. */
    @Test
    void noTwoLaidOutNodesOverlapInAnyRegionForAnyRingSize() {
        double disc = 34.0 / MapTransform.SLOT;
        double margin = 4.0 / MapTransform.SLOT;
        for (int n : new int[] {0, 1, 5, 9, 14, 30}) {
            Map<String, Point> all = Constellation.arrange(real(Fixtures.LEVELS, ARMS), real(Fixtures.LORDS, ARMS), ring(n));
            List<Map.Entry<String, Point>> l = new ArrayList<>(all.entrySet());
            for (int i = 0; i < l.size(); i++) {
                for (int j = i + 1; j < l.size(); j++) {
                    Point a = l.get(i).getValue(), b = l.get(j).getValue();
                    double d = Math.hypot(a.x() - b.x(), a.y() - b.y());
                    assertTrue(d >= disc + margin, l.get(i).getKey() + " and " + l.get(j).getKey() + " are " + d * MapTransform.SLOT + " px apart (ring of " + n + ")");
                    assertTrue(d >= Constellation.MIN_DIST - 1e-9, l.get(i).getKey() + " and " + l.get(j).getKey() + " closer than the layout minimum");
                }
            }
        }
    }

    @Test
    void theEitherOrPairsOfEveryRealTreeStandSideBySideWithAGap() {
        Map<String, Point> all = Constellation.arrange(real(Fixtures.LEVELS, ARMS), real(Fixtures.LORDS, ARMS), ring(9));
        int pairs = 0;
        for (int k = 0; k < Fixtures.LEVELS.size() + Fixtures.LORDS.size(); k++) {
            String name = k < 3 ? Fixtures.LEVELS.get(k) : Fixtures.LORDS.get(k - 3);
            Region r = ARMS.get(k % 3);
            List<ShapeNode> stack = new ArrayList<>(List.of(Fixtures.shape(name)));
            while (!stack.isEmpty()) {
                ShapeNode s = stack.remove(stack.size() - 1);
                stack.addAll(s.children());
                if (s.skills().size() == 2) {
                    Point a = all.get(NodeIds.foreign(s.skills().get(0), r)), b = all.get(NodeIds.foreign(s.skills().get(1), r));
                    assertTrue(Math.hypot(a.x() - b.x(), a.y() - b.y()) >= 1.4 - 1e-9, name + " pair " + s.skills());
                    pairs++;
                }
            }
        }
        assertTrue(pairs >= 15, "the real trees hold " + pairs + " either-or pairs");
    }}

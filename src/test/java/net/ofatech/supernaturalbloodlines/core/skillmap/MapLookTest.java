package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Connector geometry, either-or forks, node looks, and the fit and clip maths at the size of a book page. */
class MapLookTest {
    @Test
    void aConnectorIsOneStraightSegmentBetweenTheDiscEdges() {
        double[] s = Connector.between(0, 0, 100, 0, 10, 10);
        assertEquals(10, s[0], 1e-9);
        assertEquals(0, s[1], 1e-9);
        assertEquals(90, s[2], 1e-9);
        double[] d = Connector.between(0, 0, 30, 40, 5, 5);
        assertEquals(3, d[0], 1e-9);
        assertEquals(4, d[1], 1e-9);
        assertEquals(27, d[2], 1e-9);
        assertEquals(36, d[3], 1e-9);
        // both ends on the line through the centres: no elbow
        assertEquals(d[1] / d[0], d[3] / d[2], 1e-9);
    }

    @Test
    void twoDiscsThatTouchHaveNoLine() {
        double[] s = Connector.between(0, 0, 15, 0, 10, 10);
        assertEquals(s[0], s[2], 1e-9);
    }

    @Test
    void dashesCoverTheLineInOrderAndCrawlWithTheOffset() {
        List<double[]> a = Connector.dashes(30, 6, 4, 0);
        assertEquals(3, a.size());
        assertEquals(0, a.get(0)[0], 1e-9);
        assertEquals(6, a.get(0)[1], 1e-9);
        assertEquals(10, a.get(1)[0], 1e-9);
        List<double[]> b = Connector.dashes(30, 6, 4, 2);
        assertEquals(0, b.get(0)[0], 1e-9);
        assertEquals(4, b.get(0)[1], 1e-9);
        assertTrue(Connector.dashes(0, 6, 4, 0).isEmpty());
    }

    @Test
    void aLinkIsLitBetweenOwnedGoldTowardWhatCanBeBoughtGhostToPreviews() {
        assertEquals(Connector.Look.LIT, Connector.look(NodeState.OWNED, NodeState.OWNED));
        assertEquals(Connector.Look.NEXT, Connector.look(NodeState.OWNED, NodeState.AVAILABLE));
        assertEquals(Connector.Look.IDLE, Connector.look(NodeState.LOCKED, NodeState.LOCKED));
        assertEquals(Connector.Look.IDLE, Connector.look(NodeState.AVAILABLE, NodeState.LOCKED));
        assertEquals(Connector.Look.GHOST, Connector.look(NodeState.PREVIEW, NodeState.PREVIEW));
        assertEquals(Connector.Look.GHOST, Connector.look(NodeState.OWNED, NodeState.PREVIEW));
    }

    private static MapNode node(String id, String exclusive) {
        return new MapNode(id, MapNode.Source.VAMPIRISM, Region.VAMPIRE, PointKind.VAMPIRE, 1, List.of(), exclusive, NodeKind.PASSIVE, false, id, "", null);
    }

    @Test
    void anEitherOrPairGetsOneMarkBetweenItsTwoDiscs() {
        List<MapNode> nodes = List.of(node("a", "g"), node("b", "g"), node("c", null), node("d", "h"));
        SkillMapGraph g = SkillMapGraph.build(nodes, Map.of("a", new Point(0, 0), "b", new Point(2, 0), "c", new Point(5, 5), "d", new Point(9, 9)));
        List<Forks.Fork> forks = Forks.of(g.nodes(), g);
        assertEquals(1, forks.size(), "a group of one is no fork");
        assertEquals(List.of("a", "b"), forks.get(0).ids());
        assertEquals(1.0, forks.get(0).x(), 1e-9);
        assertEquals(0.0, forks.get(0).y(), 1e-9);
    }

    @Test
    void nodeLooksFollowTheStates() {
        assertEquals(1f, NodeLook.of(NodeState.OWNED, false).iconAlpha());
        assertTrue(NodeLook.of(NodeState.OWNED, false).glow());
        NodeLook av = NodeLook.of(NodeState.AVAILABLE, false);
        assertTrue(av.goldRing() && av.halo() && av.plus() && av.pulses());
        assertEquals(0.35f, NodeLook.of(NodeState.PREVIEW, false).iconAlpha(), 1e-6);
        assertTrue(NodeLook.of(NodeState.PREVIEW, false).lock());
        assertFalse(NodeLook.of(NodeState.LOCKED, false).lock());
        assertTrue(NodeLook.of(NodeState.LOCKED, false).iconAlpha() < 1f);
        assertFalse(NodeLook.of(NodeState.AVAILABLE, true).pulses(), "a node a search does not match does not pulse");
        assertTrue(NodeLook.of(NodeState.OWNED, true).iconAlpha() < NodeLook.of(NodeState.OWNED, false).iconAlpha());
    }

    // ---- fit and clip at the size of a book page (a 496 x 300 book: a page's map is about 224 x 214)

    @Test
    void aBoxFitsInAPageSizedViewWithItsMarginAndIsCentred() {
        MapTransform t = new MapTransform(224, 214);
        t.fit(new double[] {-6, -10, 6, 10}, 10, 1.0);
        assertTrue(t.zoom() >= MapTransform.MIN_ZOOM && t.zoom() <= MapTransform.MAX_ZOOM);
        for (double[] corner : new double[][] {{-6.5, -10.5}, {6.5, 10.5}}) {
            double x = t.toScreenX(corner[0]), y = t.toScreenY(corner[1]);
            assertTrue(x >= 10 - 1e-6 && x <= 224 - 10 + 1e-6, "x " + x);
            assertTrue(y >= 10 - 1e-6 && y <= 214 - 10 + 1e-6, "y " + y);
        }
        assertEquals(112, t.toScreenX(0), 1e-9);
        assertEquals(107, t.toScreenY(0), 1e-9);
    }

    @Test
    void aSmallBoxIsNeverBlownUpPastTheCap() {
        MapTransform t = new MapTransform(224, 214);
        t.fit(new double[] {0, 0, 0, 0}, 10, 1.0);
        assertEquals(1.0, t.zoom(), 1e-9);
    }

    @Test
    void aHugeBoxStopsAtTheLowestZoomInsteadOfShrinkingToNothing() {
        assertEquals(MapTransform.MIN_ZOOM, MapTransform.fitZoom(224, 214, 5000, 5000, 10), 1e-9);
    }

    @Test
    void theViewPortConvertsAndClips() {
        ViewPort v = new ViewPort(250, 20, 224, 214);
        assertTrue(v.contains(250, 20));
        assertFalse(v.contains(474, 100), "right edge is outside");
        assertFalse(v.contains(249, 100));
        assertEquals(10, v.localX(260), 1e-9);
        assertEquals(5, v.localY(25), 1e-9);
        assertTrue(v.shows(245, 100, 6), "a disc half over the edge shows");
        assertFalse(v.shows(200, 100, 6), "a disc wholly outside does not");
        ViewPort under = v.below(16);
        assertEquals(36, under.y());
        assertEquals(198, under.h());
    }

    @Test
    void aClickInThePageMapPicksTheNodeUnderIt() {
        ViewPort v = new ViewPort(250, 20, 224, 214);
        MapTransform t = new MapTransform(v.w(), v.h());
        MapNode a = node("a", null), b = node("b", null);
        SkillMapGraph g = SkillMapGraph.build(List.of(a, b), Map.of("a", new Point(0, 0), "b", new Point(3, 0)));
        t.fit(g.bounds(n -> true), 12, 1.0);
        double sx = v.x() + t.toScreenX(3), sy = v.y() + t.toScreenY(0);
        assertTrue(v.contains(sx, sy));
        assertEquals("b", g.at(t.toWorldX(v.localX(sx)), t.toWorldY(v.localY(sy)), 0.5).orElseThrow().id());
    }
}

package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapBuilderTest {
    private static MapNode ours(String id) {
        return new MapNode(id, MapNode.Source.SUPERNATURAL, Region.SUPERNATURAL, PointKind.SUPERNATURAL, 1, List.of(), null, NodeKind.PASSIVE, false, id, "", null);
    }

    private static OursData ours() {
        return new OursData(List.of(ours("S-1"), ours("S-2")), List.of(new OursLayout.Entry("S-1", 0, 0), new OursLayout.Entry("S-2", 1, 0)),
                Map.of("S-1", NodeStatus.OWNED, "S-2", NodeStatus.AVAILABLE), 4);
    }

    private static void nodes(ShapeNode n, ShapeNode parent, Region r, boolean lord, List<MapNode> out) {
        for (String s : n.skills()) {
            PointKind pk = PointKind.valueOf(r.name());
            out.add(new MapNode(s, r == Region.WEREWOLF ? MapNode.Source.WEREWOLVES : MapNode.Source.VAMPIRISM, r, pk, 1,
                    parent == null ? List.of() : parent.skills(), n.skills().size() > 1 ? n.id() : null, NodeKind.PASSIVE, lord, s, "", null));
        }
        n.children().forEach(c -> nodes(c, n, r, lord, out));
    }

    private static ForeignData foreign(Set<Region> live) {
        List<MapNode> nodes = new java.util.ArrayList<>();
        Map<Region, ShapeNode> level = new EnumMap<>(Region.class);
        Map<Region, ShapeNode> lord = new EnumMap<>(Region.class);
        Map<PointKind, Integer> credits = new EnumMap<>(PointKind.class);
        for (Region r : List.of(Region.VAMPIRE, Region.HUNTER, Region.WEREWOLF)) {
            String base = r.name().toLowerCase();
            ShapeNode l = NodeIds.qualify(Fixtures.shape(base + "_level"), r);
            ShapeNode d = NodeIds.qualify(Fixtures.shape(base + "_lord"), r);
            level.put(r, l);
            lord.put(r, d);
            nodes(l, null, r, false, nodes);
            nodes(d, null, r, true, nodes);
            credits.put(PointKind.valueOf(r.name()), 3);
        }
        return new ForeignData(nodes, level, lord, Map.of(), credits, live, null, null);
    }

    @Test
    void withNoModsTheMapIsOurRegionAloneAndOnlyOurCredits() {
        MapBuilder.Built b = MapBuilder.build(ours(), null, false, false, true);
        assertEquals(2, b.graph().nodes().size());
        assertEquals(Map.of(PointKind.SUPERNATURAL, 4), b.credits());
        assertNull(b.problem());
        assertEquals(RegionAccess.Access.ABSENT, b.access().get(Region.VAMPIRE));
    }

    @Test
    void aVampireSeesItsOwnRegionLiveAndTheOthersAsPreviews() {
        MapBuilder.Built b = MapBuilder.build(ours(), foreign(Set.of(Region.VAMPIRE, Region.SUPERNATURAL)), true, true, true);
        assertEquals(Map.of(PointKind.VAMPIRE, 3, PointKind.SUPERNATURAL, 4), b.credits(), "only the live regions' credits");
        long previews = b.graph().nodes().stream().filter(n -> b.status().get(n.id()).state() == NodeState.PREVIEW).count();
        assertTrue(previews > 50, "previews " + previews);
        assertTrue(b.graph().nodes().stream().filter(n -> n.region() == Region.VAMPIRE).allMatch(n -> b.status().get(n.id()).state() != NodeState.PREVIEW));
        assertTrue(b.graph().nodes().stream().filter(n -> n.region() == Region.HUNTER).allMatch(n -> b.status().get(n.id()).reason() == LockReason.NOT_YOUR_KIND));
    }

    @Test
    void previewsOffRemovesTheOtherRegionsFromTheMap() {
        MapBuilder.Built b = MapBuilder.build(ours(), foreign(Set.of(Region.WEREWOLF, Region.SUPERNATURAL)), true, true, false);
        assertTrue(b.graph().nodes().stream().allMatch(n -> n.region() == Region.WEREWOLF || n.region() == Region.SUPERNATURAL));
    }

    @Test
    void anAbsentWerewolvesModRemovesItsRegionEvenWhenTheDataIsThere() {
        MapBuilder.Built b = MapBuilder.build(ours(), foreign(Set.of(Region.VAMPIRE, Region.SUPERNATURAL)), true, false, true);
        assertFalse(b.graph().nodes().stream().anyMatch(n -> n.region() == Region.WEREWOLF));
        assertTrue(b.graph().nodes().stream().anyMatch(n -> n.region() == Region.HUNTER));
    }

    @Test
    void aBrokenShapeKeepsTheMapOpenAndReportsOneLine() {
        ForeignData f = foreign(Set.of(Region.VAMPIRE, Region.SUPERNATURAL));
        ShapeNode dup = new ShapeNode("x", List.of("a#vampire"), List.of(new ShapeNode("y", List.of("a#vampire"), List.of())));
        Map<Region, ShapeNode> level = new EnumMap<>(f.level());
        level.put(Region.VAMPIRE, dup);
        MapBuilder.Built b = MapBuilder.build(ours(), new ForeignData(f.nodes(), level, f.lord(), f.status(), f.credits(), f.live(), null, null), true, true, true);
        assertNotNull(b.problem());
        assertTrue(!b.problem().contains("\n"));
        assertEquals(0, b.graph().nodes().size());
    }

    @Test
    void aMissingStatusIsLockedNotOwned() {
        MapBuilder.Built b = MapBuilder.build(ours(), foreign(Set.of(Region.VAMPIRE, Region.SUPERNATURAL)), true, true, true);
        MapNode any = b.graph().nodes().stream().filter(n -> n.region() == Region.VAMPIRE).findFirst().orElseThrow();
        assertEquals(NodeState.LOCKED, b.status().get(any.id()).state());
    }

    @Test
    void theSameInputsGiveTheSameMapForEveryPlayer() {
        // R339 and the hidden genes: nothing about another player or a hidden state is an input, so the map is a function of the viewer's own data
        MapBuilder.Built a = MapBuilder.build(ours(), foreign(Set.of(Region.WEREWOLF, Region.SUPERNATURAL)), true, true, true);
        MapBuilder.Built c = MapBuilder.build(ours(), foreign(Set.of(Region.WEREWOLF, Region.SUPERNATURAL)), true, true, true);
        assertEquals(a.graph().nodes(), c.graph().nodes());
        assertEquals(a.status(), c.status());
        assertEquals(a.graph().edges(), c.graph().edges());
    }
}

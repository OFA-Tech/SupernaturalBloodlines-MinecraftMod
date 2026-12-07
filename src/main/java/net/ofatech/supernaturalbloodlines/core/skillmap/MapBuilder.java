package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Puts our skills and the foreign ones together into the one map the screen draws (spec 6.2, 6.4, 7). Pure. */
public final class MapBuilder {
    /** @param status the state of every node on the map; @param credits the credits of the live regions; @param problem one log line or null */
    public record Built(SkillMapGraph graph, Map<String, NodeStatus> status, Map<Region, RegionAccess.Access> access, Map<PointKind, Integer> credits,
                        String resetFactionId, String problem) {
    }

    private MapBuilder() {
    }

    public static Built build(OursData ours, ForeignData foreign, boolean vampirismLoaded, boolean werewolvesLoaded, boolean previews) {
        Set<Region> live = foreign == null ? Set.of(Region.SUPERNATURAL) : foreign.live();
        Map<Region, RegionAccess.Access> access = RegionAccess.of(live, vampirismLoaded && foreign != null, werewolvesLoaded && foreign != null, previews);
        List<MapNode> nodes = new ArrayList<>(ours.nodes());
        Map<String, NodeStatus> status = new LinkedHashMap<>(ours.status());
        Map<Region, ShapeNode> level = new EnumMap<>(Region.class);
        Map<Region, ShapeNode> lord = new EnumMap<>(Region.class);
        Map<PointKind, Integer> credits = new EnumMap<>(PointKind.class);
        credits.put(PointKind.SUPERNATURAL, ours.sp());
        String problem = foreign == null ? null : foreign.problem();
        String reset = null;
        if (foreign != null) {
            for (MapNode n : foreign.nodes()) {
                RegionAccess.Access a = access.get(n.region());
                if (a == RegionAccess.Access.ABSENT) {
                    continue;
                }
                nodes.add(n);
                status.put(n.id(), a == RegionAccess.Access.LIVE ? foreign.status().getOrDefault(n.id(), NodeStatus.locked(LockReason.PARENT)) : NodeStatus.PREVIEW);
            }
            for (Region r : List.of(Region.VAMPIRE, Region.HUNTER, Region.WEREWOLF)) {
                if (access.get(r) != RegionAccess.Access.ABSENT) {
                    if (foreign.level().get(r) != null) {
                        level.put(r, foreign.level().get(r));
                    }
                    if (foreign.lord().get(r) != null) {
                        lord.put(r, foreign.lord().get(r));
                    }
                }
            }
            foreign.credits().forEach((k, v) -> {
                if (access.get(regionOf(k)) == RegionAccess.Access.LIVE) {
                    credits.put(k, v);
                }
            });
            reset = foreign.resetFactionId();
        }
        SkillMapGraph graph;
        try {
            graph = SkillMapGraph.build(nodes, SkillMapGraph.arrange(level, lord, OursLayout.place(ours.layout())));
        } catch (RuntimeException e) {
            graph = SkillMapGraph.build(List.of(), Map.of());
            problem = "the map could not be laid out: " + e.getMessage();
        }
        if (problem == null) {
            problem = graph.problem();
        }
        return new Built(graph, status, access, credits, reset, problem);
    }

    private static Region regionOf(PointKind k) {
        return switch (k) {
            case VAMPIRE -> Region.VAMPIRE;
            case HUNTER -> Region.HUNTER;
            case WEREWOLF -> Region.WEREWOLF;
            case SUPERNATURAL -> Region.SUPERNATURAL;
        };
    }
}

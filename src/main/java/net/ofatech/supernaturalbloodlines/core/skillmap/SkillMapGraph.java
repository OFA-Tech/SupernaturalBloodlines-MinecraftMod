package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The nodes of the map with their positions and edges. A parent that is not on the map drops that edge and is reported once. Pure. */
public final class SkillMapGraph {
    private final List<MapNode> nodes;
    private final Map<String, Point> positions;
    private final List<MapEdge> edges;
    private final String problem;

    private SkillMapGraph(List<MapNode> nodes, Map<String, Point> positions, List<MapEdge> edges, String problem) {
        this.nodes = nodes;
        this.positions = positions;
        this.edges = edges;
        this.problem = problem;
    }

    public static SkillMapGraph build(List<MapNode> all, Map<String, Point> positions) {
        List<MapNode> placed = new ArrayList<>();
        Set<String> ids = new java.util.HashSet<>();
        for (MapNode n : all) {
            if (positions.containsKey(n.id()) && ids.add(n.id())) {
                placed.add(n);
            }
        }
        List<MapEdge> edges = new ArrayList<>();
        int missing = 0;
        String first = null;
        for (MapNode n : placed) {
            for (String p : n.parents()) {
                if (ids.contains(p)) {
                    edges.add(new MapEdge(p, n.id()));
                } else {
                    missing++;
                    first = first == null ? p + " -> " + n.id() : first;
                }
            }
        }
        String problem = missing == 0 ? null : missing + " parent link(s) point at a skill that is not on the map, first " + first;
        return new SkillMapGraph(List.copyOf(placed), positions, List.copyOf(edges), problem);
    }

    public List<MapNode> nodes() {
        return nodes;
    }

    public List<MapEdge> edges() {
        return edges;
    }

    /** One log line, or null when every parent link resolved. */
    public String problem() {
        return problem;
    }

    public Point position(String id) {
        return positions.get(id);
    }

    /** The node whose centre is nearest to the point and within the radius (slots). */
    public Optional<MapNode> at(double x, double y, double radius) {
        MapNode best = null;
        double bestD = radius * radius;
        for (MapNode n : nodes) {
            Point p = positions.get(n.id());
            double d = (p.x() - x) * (p.x() - x) + (p.y() - y) * (p.y() - y);
            if (d <= bestD) {
                bestD = d;
                best = n;
            }
        }
        return Optional.ofNullable(best);
    }

    /** See {@link Constellation}: our ring at the centre, each faction's tree growing outward from it. */
    public static Map<String, Point> arrange(Map<Region, ShapeNode> level, Map<Region, ShapeNode> lord, Map<String, Point> ours) {
        return Constellation.arrange(level, lord, ours);
    }

    /**
     * Where a region's name goes: past the outer end of its arm (the node farthest from the middle, then {@code out} slots further along the same line), so it never sits on
     * a disc. Null when the region has no node.
     */
    public Point labelPoint(Region region, double out) {
        Point far = null;
        double best = -1;
        for (MapNode n : nodes) {
            if (n.region() == region) {
                Point p = positions.get(n.id());
                double d = Math.hypot(p.x(), p.y());
                if (d > best) {
                    best = d;
                    far = p;
                }
            }
        }
        if (far == null) {
            return null;
        }
        double len = Math.max(0.001, best);
        return new Point(far.x() + far.x() / len * out, far.y() + far.y() / len * out);
    }

    /** The box round the nodes the filter keeps (min x, min y, max x, max y, in slots), or null when none is kept. */
    public double[] bounds(java.util.function.Predicate<MapNode> keep) {
        double[] b = null;
        for (MapNode n : nodes) {
            if (!keep.test(n)) {
                continue;
            }
            Point p = positions.get(n.id());
            if (b == null) {
                b = new double[] {p.x(), p.y(), p.x(), p.y()};
            }
            b[0] = Math.min(b[0], p.x());
            b[1] = Math.min(b[1], p.y());
            b[2] = Math.max(b[2], p.x());
            b[3] = Math.max(b[3], p.y());
        }
        return b;
    }
}

package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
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

    /**
     * Puts the regions on the canvas: Supernatural at the centre (already centred on the origin), the Vampire arm to the left, Werewolf to the right, Hunter down; a
     * lord tree beside its level tree, on the negative cross side. Arms start {@code R} slots out, R being the larger of our block's half extent and every arm's
     * widest cross extent, plus 3, so no two regions can meet.
     */
    public static Map<String, Point> arrange(Map<Region, ShapeNode> level, Map<Region, ShapeNode> lord, Map<String, Point> ours) {
        Map<String, Point> out = new LinkedHashMap<>(ours);
        double half = 0;
        for (Point p : ours.values()) {
            half = Math.max(half, Math.max(Math.abs(p.x()), Math.abs(p.y())));
        }
        Map<Region, Dir> dirs = new EnumMap<>(Region.class);
        dirs.put(Region.VAMPIRE, Dir.LEFT);
        dirs.put(Region.WEREWOLF, Dir.RIGHT);
        dirs.put(Region.HUNTER, Dir.DOWN);
        Map<Region, Map<String, Point>> arms = new EnumMap<>(Region.class);
        double cross = 0;
        for (Map.Entry<Region, Dir> e : dirs.entrySet()) {
            Map<String, Point> arm = new LinkedHashMap<>(RegionLayout.place(level.get(e.getKey()), e.getValue()));
            ShapeNode l = lord.get(e.getKey());
            if (l != null) {
                Map<String, Point> lp = RegionLayout.place(l, e.getValue());
                double levelMin = bounds(arm.values(), e.getValue())[0];
                double lordMax = bounds(lp.values(), e.getValue())[1];
                double shift = levelMin - 2 - lordMax;
                lp.forEach((k, v) -> arm.put(k, e.getValue() == Dir.DOWN ? new Point(v.x() + shift, v.y()) : new Point(v.x(), v.y() + shift)));
            }
            double[] bc = bounds(arm.values(), e.getValue());
            cross = Math.max(cross, Math.max(Math.abs(bc[0]), Math.abs(bc[1])));
            arms.put(e.getKey(), arm);
        }
        double r = Math.ceil(Math.max(half, cross)) + 3;
        for (Map.Entry<Region, Map<String, Point>> e : arms.entrySet()) {
            Dir d = dirs.get(e.getKey());
            e.getValue().forEach((k, v) -> out.put(k, switch (d) {
                case LEFT -> new Point(v.x() - r, v.y());
                case RIGHT -> new Point(v.x() + r, v.y());
                case DOWN -> new Point(v.x(), v.y() + r);
            }));
        }
        return out;
    }

    /** min and max of the cross coordinate (y for LEFT and RIGHT, x for DOWN); {0, 0} for no points. */
    private static double[] bounds(Iterable<Point> pts, Dir d) {
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        boolean any = false;
        for (Point p : pts) {
            double c = d == Dir.DOWN ? p.x() : p.y();
            min = Math.min(min, c);
            max = Math.max(max, c);
            any = true;
        }
        return any ? new double[] {min, max} : new double[] {0, 0};
    }
}

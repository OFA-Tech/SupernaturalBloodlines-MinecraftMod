package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lays one skill tree shape out as a tidy tree (spec 6.2): depth along the arm axis, one slot between siblings, a node with two skills takes two slots of cross
 * breadth with its skills side by side, a parent sits over the middle of its children. Deterministic, keyed by skill id. Pure.
 */
public final class RegionLayout {
    /** 64 px of depth per node at 56 px per slot. */
    public static final double DEPTH_STEP = 64.0 / 56.0;

    private RegionLayout() {
    }

    /** @throws IllegalArgumentException (one line) on a duplicate node or skill id, which is also what a cycle looks like */
    public static Map<String, Point> place(ShapeNode root, Dir dir) {
        Map<String, Point> out = new LinkedHashMap<>();
        if (root == null) {
            return out;
        }
        check(root, new HashSet<>(), new HashSet<>());
        put(root, 0, 0, dir, out);
        return out;
    }

    private static void check(ShapeNode n, Set<String> nodes, Set<String> skills) {
        if (n == null) {
            throw new IllegalArgumentException("a shape has a null node");
        }
        if (!nodes.add(n.id())) {
            throw new IllegalArgumentException("shape node " + n.id() + " appears twice (a cycle or a duplicate)");
        }
        for (String s : n.skills()) {
            if (!skills.add(s)) {
                throw new IllegalArgumentException("skill " + s + " appears twice in a shape");
            }
        }
        for (ShapeNode c : n.children()) {
            check(c, nodes, skills);
        }
    }

    /** Cross breadth of a subtree in slots. */
    static double breadth(ShapeNode n) {
        double sum = 0;
        for (ShapeNode c : n.children()) {
            sum += breadth(c);
        }
        return Math.max(n.skills().size(), sum);
    }

    private static void put(ShapeNode n, int depth, double start, Dir dir, Map<String, Point> out) {
        double b = breadth(n);
        double centre = start + b / 2;
        List<String> skills = n.skills();
        for (int i = 0; i < skills.size(); i++) {
            out.put(skills.get(i), at(depth, centre + (i - (skills.size() - 1) / 2.0), dir));
        }
        double sum = 0;
        for (ShapeNode c : n.children()) {
            sum += breadth(c);
        }
        double cs = start + (b - sum) / 2;
        for (ShapeNode c : n.children()) {
            put(c, depth + 1, cs, dir, out);
            cs += breadth(c);
        }
    }

    private static Point at(int depth, double cross, Dir dir) {
        double d = depth * DEPTH_STEP;
        return switch (dir) {
            case LEFT -> new Point(-d, cross);
            case RIGHT -> new Point(d, cross);
            case DOWN -> new Point(cross, d);
        };
    }
}


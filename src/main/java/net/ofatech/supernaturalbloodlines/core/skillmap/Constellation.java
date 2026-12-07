package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The whole map as one constellation (R530): our skills in a ring round the player's portrait at the origin, and each faction's tree growing outward from that ring as
 * a fan, the Vampire arm to the left, the Werewolf arm to the right, the Hunter arm below, a lord tree at the far end of its arm. An arm starts a short gap past the
 * ring and spreads only as far as it must for no two skills to touch: its fan is widened step by step until they clear, and the whole arm pushed out if that is not
 * enough, so there are no plates and no empty stretches between the regions. Reuses {@link RegionLayout}'s tidy tree for the order and the breadth of a tree. Pure.
 */
public final class Constellation {
    /** The least distance between two skills' centres, in slots: 78 px at full zoom, so two 34 px discs have 44 px between them (room for the "or" mark of an either-or pair). */
    public static final double MIN_DIST = 1.4;
    /** The open space between the ring and the first skill of an arm. */
    public static final double GAP = 1.5;
    private static final double[] SPANS = {Math.toRadians(100), Math.toRadians(125), Math.toRadians(150), Math.toRadians(175)};
    private static final double STEP_FROM = 1.0;
    private static final double STEP_TO = 3.4;
    private static final double STEP_BY = 0.12;
    private static final double PUSH = 0.5;
    private static final int PUSH_LIMIT = 4;

    private Constellation() {
    }

    /** The direction an arm grows in, as the angle of its axis (screen y is down: pi/2 is below). */
    public static double axis(Region r) {
        return switch (r) {
            case VAMPIRE -> Math.PI;
            case WEREWOLF -> 0;
            case HUNTER -> Math.PI / 2;
            case SUPERNATURAL -> 0;
        };
    }

    public static Map<String, Point> arrange(Map<Region, ShapeNode> level, Map<Region, ShapeNode> lord, Map<String, Point> ours) {
        Map<String, Point> out = new LinkedHashMap<>(ours);
        double ring = OursLayout.outerRadius(ours.values());
        for (Region r : new Region[] {Region.WEREWOLF, Region.VAMPIRE, Region.HUNTER}) {
            ShapeNode lv = level.get(r);
            ShapeNode lo = lord.get(r);
            if (lv == null && lo == null) {
                continue;
            }
            out.putAll(arm(r, lv, lo, ring + GAP, out));
        }
        relax(out, ours.keySet());
        return out;
    }

    /** One arm, placed as close as it can be without touching what is already on the map. */
    static Map<String, Point> arm(Region r, ShapeNode level, ShapeNode lord, double start, Map<String, Point> placed) {
        Map<String, double[]> lv = level == null ? Map.of() : tidy(level);
        Map<String, double[]> lo = lord == null ? Map.of() : tidy(lord);
        double breadth = Math.max(6, extent(lv));
        double axis = axis(r);
        Map<String, Point> best = null;
        int bestBad = Integer.MAX_VALUE;
        double bestReach = Double.MAX_VALUE;
        for (int push = 0; push <= PUSH_LIMIT; push++) {
            for (double span : SPANS) {
                for (double step = STEP_FROM; step <= STEP_TO + 1e-9; step += STEP_BY) {
                    Map<String, Point> arm = layer(lv, lo, axis, start + push * PUSH, step, span, breadth);
                    int bad = violations(arm, placed);
                    double reach = 0;
                    for (Point p : arm.values()) {
                        reach = Math.max(reach, Math.hypot(p.x(), p.y()));
                    }
                    if (bad < bestBad || bad == bestBad && reach < bestReach) {
                        bestBad = bad;
                        bestReach = reach;
                        best = arm;
                    }
                }
            }
            if (bestBad == 0) {
                break; // a fan at this distance clears: the compact one of them, no need to go further out
            }
        }
        return best;
    }

    /**
     * Pushes apart any two skills closer than {@link #MIN_DIST} (each by half of what is missing, along the line between them), until none is or the passes run out.
     * The ring's skills ({@code fixed}) never move. Deterministic: the map's order decides.
     */
    static void relax(Map<String, Point> all, java.util.Set<String> fixed) {
        List<String> ids = new ArrayList<>(all.keySet());
        for (int pass = 0; pass < 400; pass++) {
            boolean moved = false;
            for (int i = 0; i < ids.size(); i++) {
                for (int j = i + 1; j < ids.size(); j++) {
                    String ka = ids.get(i), kb = ids.get(j);
                    boolean fa = fixed.contains(ka), fb = fixed.contains(kb);
                    if (fa && fb) {
                        continue;
                    }
                    Point a = all.get(ka), b = all.get(kb);
                    double dx = b.x() - a.x(), dy = b.y() - a.y();
                    double d = Math.hypot(dx, dy);
                    if (d >= MIN_DIST - 1e-9) {
                        continue;
                    }
                    if (d < 1e-6) {
                        dx = 1;
                        dy = 0;
                        d = 1;
                    }
                    double push = (MIN_DIST - d + 1e-4) / (fa || fb ? 1 : 2);
                    double ux = dx / d * push, uy = dy / d * push;
                    if (!fa) {
                        a = new Point(a.x() - ux, a.y() - uy);
                        all.put(ka, a);
                    }
                    if (!fb) {
                        b = new Point(b.x() + ux, b.y() + uy);
                        all.put(kb, b);
                    }
                    moved = true;
                }
            }
            if (!moved) {
                return;
            }
        }
    }

    private static int violations(Map<String, Point> arm, Map<String, Point> placed) {
        List<Point> all = new ArrayList<>(arm.values());
        int bad = 0;
        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                if (!far(all.get(i), all.get(j))) {
                    bad++;
                }
            }
            for (Point b : placed.values()) {
                if (!far(all.get(i), b)) {
                    bad++;
                }
            }
        }
        return bad;
    }
    /** The tidy tree of a shape as (depth, cross) with the cross centred on 0. */
    private static Map<String, double[]> tidy(ShapeNode n) {
        Map<String, Point> p = RegionLayout.place(n, Dir.RIGHT);
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (Point q : p.values()) {
            lo = Math.min(lo, q.y());
            hi = Math.max(hi, q.y());
        }
        double mid = (lo + hi) / 2;
        Map<String, double[]> out = new LinkedHashMap<>();
        for (Map.Entry<String, Point> e : p.entrySet()) {
            out.put(e.getKey(), new double[] {e.getValue().x(), e.getValue().y() - mid});
        }
        return out;
    }

    private static double extent(Map<String, double[]> t) {
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (double[] v : t.values()) {
            lo = Math.min(lo, v[1]);
            hi = Math.max(hi, v[1]);
        }
        return t.isEmpty() ? 0 : hi - lo + 1;
    }

    private static Map<String, Point> layer(Map<String, double[]> level, Map<String, double[]> lord, double axis, double start, double step, double span, double breadth) {
        Map<String, Point> out = new LinkedHashMap<>();
        double far = start;
        for (Map.Entry<String, double[]> e : level.entrySet()) {
            double radius = start + e.getValue()[0] * step;
            double angle = axis + e.getValue()[1] * span / breadth;
            out.put(e.getKey(), new Point(radius * Math.cos(angle), radius * Math.sin(angle)));
            far = Math.max(far, radius);
        }
        // the lord tree goes on straight from the far end of the level tree, in a column no wider than its own breadth
        double lordStart = level.isEmpty() ? start : far + GAP;
        for (Map.Entry<String, double[]> e : lord.entrySet()) {
            double along = lordStart + e.getValue()[0] * step;
            double across = e.getValue()[1] * 1.15;
            out.put(e.getKey(), new Point(along * Math.cos(axis) - across * Math.sin(axis), along * Math.sin(axis) + across * Math.cos(axis)));
        }
        return out;
    }

    private static boolean far(Point a, Point b) {
        return Math.hypot(a.x() - b.x(), a.y() - b.y()) >= MIN_DIST;
    }
}

package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lays our own skills out as a ring (or rings) around the player's portrait at the origin (R530): the trees of one race side by side, a tree's skills in rung order,
 * clockwise from the top. A ring holds as many skills as fit one slot-and-a-bit apart; a fuller list goes on to the next ring out. Pure.
 */
public final class OursLayout {
    /** Radius of the portrait disc and the first ring's distance from the middle, in slots. */
    public static final double PORTRAIT_R = 0.62;
    public static final double FIRST_RING = 2.1;
    private static final double RING_STEP = 1.35;
    private static final double SPACING = 1.2;

    public record Entry(String skill, int rung, int block) {
    }

    private OursLayout() {
    }

    public static Map<String, Point> place(List<Entry> entries) {
        Map<String, Point> out = new LinkedHashMap<>();
        List<Entry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.comparingInt(Entry::block).thenComparingInt(Entry::rung));
        int next = 0;
        double radius = FIRST_RING;
        while (next < sorted.size()) {
            int capacity = Math.max(3, (int) Math.floor(2 * Math.PI * radius / SPACING));
            int count = Math.min(capacity, sorted.size() - next);
            // a ring that is not full is spread over all of it, so a few skills do not bunch up on one side
            double offset = Math.PI * 0.5 + (radius > FIRST_RING ? Math.PI / count : 0);
            for (int i = 0; i < count; i++) {
                double a = -offset + 2 * Math.PI * i / count;
                out.put(sorted.get(next + i).skill(), new Point(radius * Math.cos(a), radius * Math.sin(a)));
            }
            next += count;
            radius += RING_STEP;
        }
        return out;
    }

    /** How far from the middle the outermost of these points is (the portrait's radius when there are none). */
    public static double outerRadius(Iterable<Point> pts) {
        double r = PORTRAIT_R;
        for (Point p : pts) {
            r = Math.max(r, Math.hypot(p.x(), p.y()));
        }
        return r;
    }
}

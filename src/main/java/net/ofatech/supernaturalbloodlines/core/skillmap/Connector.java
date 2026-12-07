package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.List;

/** The lines between nodes (R532): one straight segment from centre to centre, never an elbow. Pure. */
public final class Connector {
    private Connector() {
    }

    /** The segment (x1, y1, x2, y2) from the edge of the disc at the first centre to the edge of the disc at the second, along the straight line between the centres. */
    public static double[] between(double ax, double ay, double bx, double by, double ra, double rb) {
        double dx = bx - ax, dy = by - ay;
        double len = Math.hypot(dx, dy);
        if (len <= ra + rb) {
            return new double[] {ax, ay, ax, ay};
        }
        double ux = dx / len, uy = dy / len;
        return new double[] {ax + ux * ra, ay + uy * ra, bx - ux * rb, by - uy * rb};
    }

    /** The dashes of a line {@code len} long as (from, to) distances along it, shifted by {@code offset} so they crawl. */
    public static List<double[]> dashes(double len, double dash, double gap, double offset) {
        List<double[]> out = new ArrayList<>();
        if (len <= 0 || dash <= 0) {
            return out;
        }
        double period = dash + gap;
        double start = -(offset % period);
        for (double d = start; d < len; d += period) {
            double from = Math.max(0, d);
            double to = Math.min(len, d + dash);
            if (to > from) {
                out.add(new double[] {from, to});
            }
        }
        return out;
    }

    /** Which way a link looks: lit between two owned skills, on (gold) from an owned skill to one that can be bought, faint otherwise, ghost toward a preview. */
    public enum Look { LIT, NEXT, IDLE, GHOST }

    public static Look look(NodeState parent, NodeState child) {
        if (child == NodeState.PREVIEW || parent == NodeState.PREVIEW) {
            return Look.GHOST;
        }
        if (parent == NodeState.OWNED && child == NodeState.OWNED) {
            return Look.LIT;
        }
        if (parent == NodeState.OWNED && child == NodeState.AVAILABLE) {
            return Look.NEXT;
        }
        return Look.IDLE;
    }
}

package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lays our own skills out: one column per rung, the entries of one tree (block) stacked, blocks stacked with a gap, the whole centred on the origin. Pure. */
public final class OursLayout {
    public record Entry(String skill, int rung, int block) {
    }

    private OursLayout() {
    }

    public static Map<String, Point> place(List<Entry> entries) {
        Map<String, Point> out = new LinkedHashMap<>();
        if (entries.isEmpty()) {
            return out;
        }
        int blocks = entries.stream().mapToInt(Entry::block).max().orElse(0) + 1;
        List<Map<Integer, Integer>> fill = new ArrayList<>();
        int[] rows = new int[blocks];
        for (int i = 0; i < blocks; i++) {
            fill.add(new LinkedHashMap<>());
        }
        Map<String, double[]> raw = new LinkedHashMap<>();
        for (Entry e : entries) {
            int row = fill.get(e.block()).merge(e.rung(), 1, Integer::sum) - 1;
            rows[e.block()] = Math.max(rows[e.block()], row + 1);
            raw.put(e.skill(), new double[] {e.rung(), row, e.block()});
        }
        double[] top = new double[blocks];
        double y = 0;
        for (int i = 0; i < blocks; i++) {
            top[i] = y;
            y += rows[i] + 1;
        }
        double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = 0;
        for (double[] v : raw.values()) {
            minX = Math.min(minX, v[0]);
            maxX = Math.max(maxX, v[0]);
            maxY = Math.max(maxY, top[(int) v[2]] + v[1]);
        }
        double cx = (minX + maxX) / 2, cy = maxY / 2;
        raw.forEach((k, v) -> out.put(k, new Point(v[0] - cx, top[(int) v[2]] + v[1] - cy)));
        return out;
    }
}

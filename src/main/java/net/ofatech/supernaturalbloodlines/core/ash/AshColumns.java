package net.ofatech.supernaturalbloodlines.core.ash;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Where the mountain ash of one level is, and which columns of the map it shuts in (R482). Pure: no game classes, the game side
 * feeds it the cells of the loaded line blocks. A cell is any block that holds ash on any face (floor, ceiling or wall coat).
 *
 * <p>The barrier is a column: the height of the ash does not matter, so a column of the map is a wall when any cell in it holds ash,
 * and the columns a flood fill (4 neighbours, so a diagonal join closes) cannot leave are {@link Status#INSIDE} a ring when the area
 * they make is at most {@link #MAX_SPAN} across. Results are cached until a cell is added or removed. A cell in a chunk that is not
 * loaded is not here, so a ring that reaches into one is open.
 */
public final class AshColumns {
    public enum Status { INSIDE, OUTSIDE, ON_LINE }

    /** The widest area (in columns, along x or z) that counts as the inside of a ring; a bigger one is open ground. */
    public static final int MAX_SPAN = 65;
    /** How far above a line's cell an open line still turns a walker back (blocks); the collision shape alone cannot reach that high. */
    public static final int OPEN_HEIGHT = 8;
    /** The same for a piece of a closed ring: the whole height of the world. */
    public static final int RING_HEIGHT = 4096;

    public static final int ON_LINE_REGION = -1;
    public static final int OPEN_REGION = 0;

    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final Map<Long, Set<Integer>> columns = new HashMap<>();
    private final Map<Long, Integer> chunks = new HashMap<>();
    private final Map<Long, Integer> inside = new HashMap<>();
    private int cells;
    private int version;
    private int lastRegion;

    public static long key(int x, int z) {
        return ((long) x << 32) ^ (z & 0xffffffffL);
    }

    private static long chunkKey(int x, int z) {
        return key(x >> 4, z >> 4);
    }

    public boolean isEmpty() {
        return cells == 0;
    }

    public boolean hasCell(int x, int y, int z) {
        Set<Integer> ys = columns.get(key(x, z));
        return ys != null && ys.contains(y);
    }

    /** Adds a cell; adding it again changes nothing. */
    public void add(int x, int y, int z) {
        if (columns.computeIfAbsent(key(x, z), k -> new HashSet<>()).add(y)) {
            cells++;
            chunks.merge(chunkKey(x, z), 1, Integer::sum);
            inside.clear();
            version++;
        }
    }

    public void remove(int x, int y, int z) {
        long col = key(x, z);
        Set<Integer> ys = columns.get(col);
        if (ys == null || !ys.remove(y)) {
            return;
        }
        if (ys.isEmpty()) {
            columns.remove(col);
        }
        cells--;
        chunks.merge(chunkKey(x, z), -1, Integer::sum);
        chunks.remove(chunkKey(x, z), 0);
        inside.clear();
        version++;
    }

    /** Whether any cell is in the chunk (cx, cz) or within {@code radius} chunks of it. */
    public boolean anyNear(int cx, int cz, int radius) {
        if (cells == 0) {
            return false;
        }
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (chunks.containsKey(key(cx + dx, cz + dz))) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean wall(int x, int z) {
        return columns.containsKey(key(x, z));
    }

    /**
     * Whether a cell of the line is within {@code height} blocks below the feet at {@code feetY} (or one above): an entity over the
     * line, as in a jump over an open one.
     */
    public boolean lineAround(int x, int z, double feetY, int height) {
        Set<Integer> ys = columns.get(key(x, z));
        if (ys == null) {
            return false;
        }
        int feet = (int) Math.floor(feetY);
        for (int y = feet - height; y <= feet + 1; y++) {
            if (ys.contains(y)) {
                return true;
            }
        }
        return false;
    }

    /** How high above its cell the line in this column turns an entity back: all the way for a piece of a closed ring, {@link #OPEN_HEIGHT} for an open line. */
    public int reach(int x, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (region(x + dx, z + dz) > OPEN_REGION) {
                    return RING_HEIGHT;
                }
            }
        }
        return OPEN_HEIGHT;
    }

    public boolean insideAnyRing(int x, int z) {
        return status(x, z) == Status.INSIDE;
    }

    public Status status(int x, int z) {
        int r = region(x, z);
        return r == ON_LINE_REGION ? Status.ON_LINE : r == OPEN_REGION ? Status.OUTSIDE : Status.INSIDE;
    }

    /** Changes every time a cell is added or removed: what an entity remembers about the sides of a ring is stale after that. */
    public int version() {
        return version;
    }

    /**
     * The area a column belongs to: {@link #ON_LINE_REGION} for a column holding ash, {@link #OPEN_REGION} for open ground, and for the
     * inside of a ring a number that is the same for every column of that ring and different for another ring (until the next change).
     */
    public int region(int x, int z) {
        if (wall(x, z)) {
            return ON_LINE_REGION;
        }
        if (cells == 0) {
            return OPEN_REGION;
        }
        Integer known = inside.get(key(x, z));
        return known != null ? known : fill(x, z);
    }

    /** The flood fill from a free column; every column it visits has the answer of the whole area it belongs to. */
    private int fill(int sx, int sz) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[] {sx, sz});
        seen.add(key(sx, sz));
        int minX = sx;
        int maxX = sx;
        int minZ = sz;
        int maxZ = sz;
        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            for (int[] d : STEPS) {
                int x = c[0] + d[0];
                int z = c[1] + d[1];
                if (wall(x, z) || !seen.add(key(x, z))) {
                    continue;
                }
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minZ = Math.min(minZ, z);
                maxZ = Math.max(maxZ, z);
                if (maxX - minX + 1 > MAX_SPAN || maxZ - minZ + 1 > MAX_SPAN) {
                    for (long k : seen) {
                        inside.put(k, OPEN_REGION);
                    }
                    return OPEN_REGION;
                }
                queue.add(new int[] {x, z});
            }
        }
        int id = ++lastRegion;
        for (long k : seen) {
            inside.put(k, id);
        }
        return id;
    }
}

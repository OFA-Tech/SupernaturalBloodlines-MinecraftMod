package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * The face marks drawn on a skin's own eyes: a 64x64 mask in the skin's layout (ARGB), made from where the eyes were found ({@link FaceMap}) instead of at
 * Steve's pixels. The mask goes on the head's front face (x 8 to 15, y 8 to 15), or on the hat overlay's (x 40 to 47) when the overlay covers the eyes. Pure.
 */
public final class FaceMask {
    private static final int SIZE = 64;
    private static final int BLACK = 0xFF000000;
    private static final int IRIS = 0xFFE01010;
    private static final int VEIN = 0xAA280610;
    private static final int OVERLAY_DX = 32;

    private FaceMask() {
    }

    /** The mask of a face piece ({@code kakugan}, {@code ghoul_veins}, {@code wolf_eyes}); empty for any other name. */
    public static int[] paint(String piece, FaceMap map, boolean onOverlay) {
        int[] out = new int[SIZE * SIZE];
        int dx = 8 + (onOverlay ? OVERLAY_DX : 0);
        FaceMap.Eyes e = map.eyes();
        switch (piece) {
            case "kakugan" -> {
                put(out, dx, e.row(), e.leftSclera(), BLACK);
                put(out, dx, e.row(), e.rightSclera(), BLACK);
                put(out, dx, e.row(), e.leftIris(), IRIS);
                put(out, dx, e.row(), e.rightIris(), IRIS);
            }
            case "wolf_eyes" -> {
                put(out, dx, e.row(), e.leftSclera(), 0xFFC8C8C8);
                put(out, dx, e.row(), e.rightSclera(), 0xFFC8C8C8);
                put(out, dx, e.row(), e.leftIris(), 0xFFFFFFFF);
                put(out, dx, e.row(), e.rightIris(), 0xFFFFFFFF);
                for (int x : new int[] {e.leftSclera(), e.leftIris(), e.rightIris(), e.rightSclera()}) {
                    for (int y : new int[] {e.row() - 1, e.row() + 1}) {
                        if (y > map.hairLine()) {
                            put(out, dx, y, x, 0xFF303030);
                        }
                    }
                }
            }
            case "ghoul_veins" -> {
                int outerLeft = e.leftX();
                int outerRight = e.rightX() + e.width() - 1;
                // {steps outward from the eye's outer pixel, rows from the eye}: above, beside, below, and a row further down beside
                int[][] marks = {{0, -1}, {1, 0}, {0, 1}, {1, 2}};
                for (int[] m : marks) {
                    int y = e.row() + m[1];
                    if (y > map.hairLine()) {
                        put(out, dx, y, outerLeft - m[0], VEIN);
                        put(out, dx, y, outerRight + m[0], VEIN);
                    }
                }
            }
            default -> {
            }
        }
        return out;
    }

    private static void put(int[] out, int dx, int y, int x, int argb) {
        if (x < 0 || x > 7 || y < 0 || y > 7) {
            return;
        }
        out[(8 + y) * SIZE + dx + x] = argb;
    }
}

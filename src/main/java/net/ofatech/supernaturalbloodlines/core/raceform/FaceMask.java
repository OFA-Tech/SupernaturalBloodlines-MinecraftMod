package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * The face marks drawn on a skin's own eyes: a 64x64 mask in the skin's layout (ARGB), made from where the eyes were found ({@link FaceMap}) instead of at
 * Steve's pixels. The mask goes on the head's front face (x 8 to 15, y 8 to 15), or on the hat overlay's (x 40 to 47) when the overlay covers the eyes. Eyes one or
 * two rows tall are painted as tall as they are. Pure.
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
                eyeColumns(out, dx, e, e.leftSclera(), BLACK);
                eyeColumns(out, dx, e, e.rightSclera(), BLACK);
                eyeColumns(out, dx, e, e.leftIris(), IRIS);
                eyeColumns(out, dx, e, e.rightIris(), IRIS);
            }
            case "wolf_eyes" -> {
                eyeColumns(out, dx, e, e.leftSclera(), 0xFFC8C8C8);
                eyeColumns(out, dx, e, e.rightSclera(), 0xFFC8C8C8);
                eyeColumns(out, dx, e, e.leftIris(), 0xFFFFFFFF);
                eyeColumns(out, dx, e, e.rightIris(), 0xFFFFFFFF);
                for (int x : new int[] {e.leftSclera(), e.leftIris(), e.rightIris(), e.rightSclera()}) {
                    for (int y : new int[] {e.row() - 1, e.row() + e.height()}) {
                        if (y > map.hairLine()) {
                            put(out, dx, y, x, 0xFF303030);
                        }
                    }
                }
            }
            case "ghoul_veins" -> {
                int outerLeft = e.leftX();
                int outerRight = e.rightX() + e.width() - 1;
                // {steps outward from the eye's outer pixel, rows from the eye's top}: above, beside, below, and a row further down beside
                int[][] marks = {{0, -1}, {1, 0}, {0, e.height()}, {1, e.height() + 1}};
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

    /** A werewolf's lit eyes on the skin's own: the iris pixels in {@code core}, the pixels round them (the whites) in {@code rim}; RGB, drawn opaque. */
    public static int[] glowEyes(FaceMap map, boolean onOverlay, int core, int rim) {
        int[] out = new int[SIZE * SIZE];
        int dx = 8 + (onOverlay ? OVERLAY_DX : 0);
        FaceMap.Eyes e = map.eyes();
        eyeColumns(out, dx, e, e.leftSclera(), 0xFF000000 | rim);
        eyeColumns(out, dx, e, e.rightSclera(), 0xFF000000 | rim);
        eyeColumns(out, dx, e, e.leftIris(), 0xFF000000 | core);
        eyeColumns(out, dx, e, e.rightIris(), 0xFF000000 | core);
        return out;
    }

    /** One column of the eyes (a pixel of an eye), as tall as the eyes are. */
    private static void eyeColumns(int[] out, int dx, FaceMap.Eyes e, int x, int argb) {
        for (int y = e.row(); y < e.row() + e.height(); y++) {
            put(out, dx, y, x, argb);
        }
    }

    private static void put(int[] out, int dx, int y, int x, int argb) {
        if (x < 0 || x > 7 || y < 0 || y > 7) {
            return;
        }
        out[(8 + y) * SIZE + dx + x] = argb;
    }
}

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
    private static final int GOLD = 0xFFE6B422;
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
                eyeColumns(out, dx, e, e.scleraColumns(), BLACK);
                eyeColumns(out, dx, e, e.irisColumns(), IRIS);
            }
            case "gold_eyes" -> eyeColumns(out, dx, e, e.irisColumns(), GOLD);
            case "gold_rim" -> {
                eyeColumns(out, dx, e, e.scleraColumns(), 0xfff8f2e2);
                eyeColumns(out, dx, e, e.irisColumns(), GOLD);
                for (int x : boxColumns(e)) {
                    put(out, dx, e.row() - 1, x, 0xff553526);
                }
            }
            case "gold_bright" -> eyeColumns(out, dx, e, boxColumns(e), GOLD);
            case "crimson_eyes" -> {
                eyeColumns(out, dx, e, e.scleraColumns(), 0xfff7f0ed);
                eyeColumns(out, dx, e, e.irisColumns(), 0xffce1837);
            }
            case "violet_eyes" -> {
                eyeColumns(out, dx, e, e.scleraColumns(), 0xfff7f0ed);
                eyeColumns(out, dx, e, e.irisColumns(), 0xffa36bde);
            }
            case "rose_eyes" -> {
                eyeColumns(out, dx, e, e.scleraColumns(), 0xfff7f0ed);
                eyeColumns(out, dx, e, e.irisColumns(), 0xffef6e94);
            }
            case "milim_eyes_blue" -> {
                eyeColumns(out, dx, e, e.scleraColumns(), 0xfff7f4f0);
                eyeColumns(out, dx, e, e.irisColumns(), 0xff3c78d8);
            }
            case "milim_eyes_slit" -> {
                eyeColumns(out, dx, e, e.scleraColumns(), 0xfff7f4f0);
                eyeColumns(out, dx, e, e.irisColumns(), 0xffa6d4f8);
                if (e.irisFillsEye()) {
                    eyeColumns(out, dx, e, new int[] {e.leftX() + 1, e.rightX()}, 0xff1c2a44);
                }
            }
            case "milim_eyes_pale" -> eyeColumns(out, dx, e, boxColumns(e), 0xffcfe9ff);
            case "azure_eyes" -> {
                eyeColumns(out, dx, e, e.irisColumns(), 0xff489ae8);
                int y = e.row() + e.height();
                put(out, dx, y, e.leftX(), 0xff214a98);
                put(out, dx, y, e.rightX() + e.width() - 1, 0xff214a98);
            }
            case "tear_lines", "tear_short", "tear_long" -> {
                int rows = piece.equals("tear_short") ? 2 : 3;
                for (int i = 0; i < rows; i++) {
                    int shift = piece.equals("tear_lines") && i == 2 ? 1 : 0;
                    int y = e.row() + e.height() + i;
                    put(out, dx, y, e.leftX() - shift, 0xffd2182c);
                    put(out, dx, y, e.rightX() + e.width() - 1 + shift, 0xffd2182c);
                }
            }
            case "storm_lines", "storm_short", "storm_wide" -> {
                int y = e.row() + e.height();
                int rows = piece.equals("storm_short") ? 2 : 3;
                for (int i = 0; i < rows; i++) {
                    int shift = piece.equals("storm_wide") ? i / 2 : i % 2;
                    for (int line : new int[] {0, 2}) {
                        put(out, dx, y + i, e.leftX() + 1 - line + shift, 0xff9a4131);
                        put(out, dx, y + i, e.rightX() + e.width() - 2 + line - shift, 0xff9a4131);
                    }
                }
            }
            case "wolf_eyes" -> {
                eyeColumns(out, dx, e, e.scleraColumns(), 0xFFC8C8C8);
                eyeColumns(out, dx, e, e.irisColumns(), 0xFFFFFFFF);
                for (int x : boxColumns(e)) {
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

    /**
     * A werewolf's glowing eyes on the skin's own: the iris pixels in {@code core}, RGB, drawn opaque. Only the iris glows; the sclera (the whites) is left as the skin
     * has it, never lit and never tinted.
     */
    public static int[] glowEyes(FaceMap map, boolean onOverlay, int core) {
        int[] out = new int[SIZE * SIZE];
        int dx = 8 + (onOverlay ? OVERLAY_DX : 0);
        eyeColumns(out, dx, map.eyes(), map.eyes().irisColumns(), 0xFF000000 | core);
        return out;
    }
    /** Every face column an eye covers, in order. */
    private static int[] boxColumns(FaceMap.Eyes e) {
        return e.width() == 2 ? new int[] {e.leftX(), e.leftX() + 1, e.rightX(), e.rightX() + 1} : new int[] {e.leftX(), e.rightX()};
    }

    /** These columns of the eyes (a pixel each), as tall as the eyes are. */
    private static void eyeColumns(int[] out, int dx, FaceMap.Eyes e, int[] xs, int argb) {
        for (int x : xs) {
            for (int y = e.row(); y < e.row() + e.height(); y++) {
                put(out, dx, y, x, argb);
            }
        }
    }

    private static void put(int[] out, int dx, int y, int x, int argb) {
        if (x < 0 || x > 7 || y < 0 || y > 7) {
            return;
        }
        out[(8 + y) * SIZE + dx + x] = argb;
    }
}

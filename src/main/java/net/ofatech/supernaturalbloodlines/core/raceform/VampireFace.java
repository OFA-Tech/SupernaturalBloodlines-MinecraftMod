package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * Vampirism's eye and fang overlays, moved to where a skin's own eyes and mouth are. Vampirism draws them from 64x64 textures made for Steve's face (eyes on row 4,
 * mouth on row 6, the face at x 8 to 15, y 8 to 15) and so they sit in the fringe of a skin whose eyes are lower. Here a texture is read as offsets from Steve's
 * face: the eye pixels of the left half move with the left eye, those of the right half with the right eye, rows move with the eye row, the eye group that sits on
 * Steve's eye row is as tall as the skin's eyes are, and the fang pixels move with the mouth. What is outside the face front is left where it is. The result is
 * a mask in the skin's layout, for the head's front face or, when the hat layer covers it, the hat layer's. Pure: ARGB ints in, ARGB ints out.
 */
public final class VampireFace {
    private static final int SIZE = 64;
    private static final int FACE_X = 8;
    private static final int FACE_Y = 8;
    private static final int OVERLAY_DX = 32;
    private static final int STEVE_EYE_ROW = 4;
    private static final int STEVE_LEFT_X = 1;
    private static final int STEVE_RIGHT_X = 5;
    private static final int STEVE_MOUTH_ROW = 6;

    private VampireFace() {
    }

    /**
     * An eyes texture moved onto the skin's eyes. {@code shrink}: a group of rows on Steve's eye row that is taller than the skin's eyes is cut to their height
     * (the player asked for it); otherwise it only grows, so a two-row design is not squeezed on a one-row skin.
     */
    public static int[] eyes(int[] texture, FaceMap map, boolean shrink, boolean onOverlay) {
        int[] out = outside(texture);
        FaceMap.Eyes e = map.eyes();
        int[][] face = face(texture);
        int dy = clamp(e.row() - STEVE_EYE_ROW, -minRow(face), 7 - maxRow(face));
        int[] group = groupOn(face, STEVE_EYE_ROW);
        int wanted = e.height();
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int argb = face[y][x];
                if (argb >>> 24 == 0) {
                    continue;
                }
                boolean left = x < 4;
                int lo = left ? e.leftX() : e.rightX();
                int nx = clamp(x + (left ? e.leftX() - STEVE_LEFT_X : e.rightX() - STEVE_RIGHT_X), lo, lo + e.width() - 1);
                if (group != null && y >= group[0] && y <= group[1]) {
                    int from = y - group[0];
                    int height = group[1] - group[0] + 1;
                    int newHeight = rowsOf(group, wanted, shrink);
                    if (from >= newHeight) {
                        continue;
                    }
                    put(out, onOverlay, nx, group[0] + dy + from, argb);
                    if (from == height - 1) {
                        for (int extra = height; extra < newHeight; extra++) {
                            put(out, onOverlay, nx, group[0] + dy + extra, argb);
                        }
                    }
                } else {
                    put(out, onOverlay, nx, y + dy, argb);
                }
            }
        }
        return out;
    }

    /** The height an eye group is drawn at: as it is, grown to the skin's eye height, and (when asked) cut to it. */
    private static int rowsOf(int[] group, int wanted, boolean shrink) {
        int height = group[1] - group[0] + 1;
        return shrink ? wanted : Math.max(height, wanted);
    }

    /**
     * A fangs texture moved onto the skin's mouth (the fitted one: the finder's mouth with the player's mouth row and x nudges): its mouth row lands on the mouth's row
     * and its centre on the mouth's centre, half a pixel rounding outward. A design that hangs below the mouth row loses the rows that fall off the chin rather than
     * being pushed back up, so a lower mouth always takes the fangs down with it. The few pixels on the eye rows (one design has them) move with the eyes.
     */
    public static int[] fangs(int[] texture, FaceMap map, boolean onOverlay) {
        int[] out = outside(texture);
        FaceMap.Eyes e = map.eyes();
        FaceMap.Mouth m = map.mouth();
        int[][] face = face(texture);
        int mouthDy = m.row() - STEVE_MOUTH_ROW;
        int mouthDx = Math.floorDiv(m.x0() + m.x1() - 6, 2);
        int eyeDy = clamp(e.row() - STEVE_EYE_ROW, -minRow(face), 7 - maxRow(face));
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int argb = face[y][x];
                if (argb >>> 24 == 0) {
                    continue;
                }
                if (y <= STEVE_EYE_ROW) {
                    boolean left = x < 4;
                    int lo = left ? e.leftX() : e.rightX();
                    int nx = clamp(x + (left ? e.leftX() - STEVE_LEFT_X : e.rightX() - STEVE_RIGHT_X), lo, lo + e.width() - 1);
                    put(out, onOverlay, nx, y + eyeDy, argb);
                } else {
                    put(out, onOverlay, x + mouthDx, y + mouthDy, argb);
                }
            }
        }
        return out;
    }

    /** True when the hat layer covers the mouth (at least half its pixels), so fangs belong on it. */
    public static boolean mouthOnOverlay(FaceMap map) {
        FaceMap.Mouth m = map.mouth();
        int total = 0;
        int under = 0;
        for (int x = m.x0(); x <= m.x1(); x++) {
            total++;
            if (map.covered(x, m.row())) {
                under++;
            }
        }
        return total > 0 && under * 2 >= total;
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------------------------------

    /** The texture with the face front cleared: what Vampirism draws elsewhere on the head stays as it was. */
    private static int[] outside(int[] texture) {
        int[] out = new int[SIZE * SIZE];
        if (texture == null || texture.length != SIZE * SIZE) {
            return out;
        }
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                boolean inFace = x >= FACE_X && x < FACE_X + 8 && y >= FACE_Y && y < FACE_Y + 8;
                out[y * SIZE + x] = inFace ? 0 : texture[y * SIZE + x];
            }
        }
        return out;
    }

    private static int[][] face(int[] texture) {
        int[][] face = new int[8][8];
        if (texture == null || texture.length != SIZE * SIZE) {
            return face;
        }
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                face[y][x] = texture[(FACE_Y + y) * SIZE + FACE_X + x];
            }
        }
        return face;
    }

    private static int minRow(int[][] face) {
        return minRowFrom(face, 0);
    }

    private static int minRowFrom(int[][] face, int from) {
        for (int y = from; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                if (face[y][x] >>> 24 != 0) {
                    return y;
                }
            }
        }
        return 7;
    }

    private static int maxRow(int[][] face) {
        for (int y = 7; y >= 0; y--) {
            for (int x = 0; x < 8; x++) {
                if (face[y][x] >>> 24 != 0) {
                    return y;
                }
            }
        }
        return 0;
    }

    /** The first and last row of the run of rows with pixels that holds {@code row}, or null when that row has none. */
    private static int[] groupOn(int[][] face, int row) {
        if (!hasPixels(face, row)) {
            return null;
        }
        int top = row;
        while (top > 0 && hasPixels(face, top - 1)) {
            top--;
        }
        int bottom = row;
        while (bottom < 7 && hasPixels(face, bottom + 1)) {
            bottom++;
        }
        return new int[] {top, bottom};
    }

    private static boolean hasPixels(int[][] face, int y) {
        for (int x = 0; x < 8; x++) {
            if (face[y][x] >>> 24 != 0) {
                return true;
            }
        }
        return false;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static void put(int[] out, boolean onOverlay, int x, int y, int argb) {
        if (x < 0 || x > 7 || y < 0 || y > 7) {
            return;
        }
        out[(FACE_Y + y) * SIZE + FACE_X + (onOverlay ? OVERLAY_DX : 0) + x] = argb;
    }
}

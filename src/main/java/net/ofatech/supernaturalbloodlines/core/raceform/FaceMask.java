package net.ofatech.supernaturalbloodlines.core.raceform;

import static net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.SKIN_COLOUR;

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

    /** Luminous Valentine's eyes (canon): deep crimson on her right, light sky blue on her left; her right eye is the one on the image's left of the face. */
    public static final int CRIMSON = 0xB01230;
    public static final int SKY = 0x8CCBF0;
    private static final java.util.Map<String, int[]> ODD_EYES = java.util.Map.of(
            "luminous_eyes", new int[] {CRIMSON, SKY},
            "luminous_eyes_swapped", new int[] {SKY, CRIMSON},
            "luminous_eyes_crimson", new int[] {CRIMSON, CRIMSON});

    private FaceMask() {
    }

    /** Frey's red gemstone on the forehead, centred between the eyes and above them: 2 by 3 pixels (small: 2 by 2, wide: 4 by 2), lit from the top left. */
    private static void gem(int[] out, int dx, FaceMap.Eyes e, String piece) {
        int mid = (e.leftX() + e.rightX() + e.width() - 1) / 2;
        int top = Math.max(0, e.row() - (piece.equals("frey_gem_small") ? 3 : 4));
        int hi = 0xffff8c8c;
        int main = 0xffd8202e;
        int dark = 0xffa1121f;
        // {column offset from the middle, row, colour}
        int[][] cells = switch (piece) {
            case "frey_gem_small" -> new int[][] {{0, 0, hi}, {1, 0, main}, {0, 1, main}, {1, 1, dark}};
            case "frey_gem_wide" -> new int[][] {{-1, 0, hi}, {0, 0, main}, {1, 0, main}, {2, 0, main}, {-1, 1, main}, {0, 1, main}, {1, 1, dark}, {2, 1, dark}};
            default -> new int[][] {{0, 0, hi}, {1, 0, main}, {0, 1, main}, {1, 1, main}, {0, 2, dark}, {1, 2, dark}};
        };
        for (int[] cell : cells) {
            put(out, dx, top + cell[1], mid + cell[0], cell[2]);
        }
    }

    /** The two iris colours (0xrrggbb, image-left eye first) of an odd-eyed piece, or null for any other piece: the Vampirism eye draw paints these in the style the player chose. */
    public static int[] oddEyes(String piece) {
        return ODD_EYES.get(piece);
    }

    /** The mask colours (ARGB) an eye piece paints its iris and its sclera in, on Steve's face (a slit eye: its pupil and its ring); 0 for a part it leaves to the skin. */
    public static int[] eyeColours(String piece) {
        int[] m = paint(piece, FaceMap.STEVE, false);
        FaceMap.Eyes e = FaceMap.STEVE.eyes();
        int row = (8 + e.row()) * SIZE + 8;
        return new int[] {m[row + e.leftIris()], m[row + e.leftSclera()]};
    }

    /**
     * The mask of an eye piece in the player's colours (owner 2026-12-13: the type is the tile, the palette sets the iris and the sclera): its iris pixels in {@code iris},
     * its sclera pixels in {@code sclera} (both 0xrrggbb, -1 to keep the piece's own), the rest as the piece paints them, times {@code keepTint} for a grey piece (-1 none).
     * A piece that paints no sclera gets one in the skin's sclera columns when a sclera colour is chosen.
     */
    public static int[] recolour(String piece, FaceMap map, boolean onOverlay, int iris, int sclera, int keepTint) {
        int[] own = eyeColours(piece);
        int[] out = paint(piece, map, onOverlay);
        for (int i = 0; i < out.length; i++) {
            int p = out[i];
            if (p >>> 24 == 0) {
                continue;
            }
            if (iris >= 0 && own[0] != 0 && p == own[0]) {
                out[i] = p & 0xFF000000 | iris;
            } else if (sclera >= 0 && own[1] != 0 && p == own[1]) {
                out[i] = p & 0xFF000000 | sclera;
            } else if (keepTint >= 0) {
                out[i] = Tint.multiply(p, keepTint);
            }
        }
        int dx = 8 + (onOverlay ? OVERLAY_DX : 0);
        FaceMap.Eyes e = map.eyes();
        if (sclera >= 0 && own[1] == 0) {
            for (int y = e.row(); y < e.row() + e.height(); y++) {
                for (int x : e.scleraColumns()) {
                    if (y >= 0 && y < 8 && x >= 0 && x < 8 && out[(8 + y) * SIZE + dx + x] >>> 24 == 0) {
                        out[(8 + y) * SIZE + dx + x] = 0xFF000000 | sclera;
                    }
                }
            }
        }
        if (iris >= 0 && piece.equals(net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.NATURAL)) {
            // Natural paints nothing of its own: the chosen iris goes on the skin's own iris
            eyeColumns(out, dx, e, e.irisColumns(), 0xFF000000 | iris);
        }
        if (iris == SKIN_COLOUR) {
            eyeColumns(out, dx, e, e.irisColumns(), 0);
        }
        if (sclera == SKIN_COLOUR) {
            eyeColumns(out, dx, e, e.scleraColumns(), 0);
        }
        return out;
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
            case "luminous_eyes", "luminous_eyes_swapped", "luminous_eyes_crimson" -> {
                int[] colours = ODD_EYES.get(piece);
                eyeColumns(out, dx, e, e.scleraColumns(), 0xfff7f0ed);
                eyeColumns(out, dx, e, e.irisColumns(true), 0xff000000 | colours[0]);
                eyeColumns(out, dx, e, e.irisColumns(false), 0xff000000 | colours[1]);
            }
            case "milim_eyes_blue" -> {
                eyeColumns(out, dx, e, e.scleraColumns(), 0xfff7f4f0);
                eyeColumns(out, dx, e, e.irisColumns(), 0xff3c78d8);
            }
            case "milim_eyes_slit" -> {
                // pale blue iris with a vertical slit pupil: where the iris fills a two-pixel eye the inner pixel is the slit; where a sclera pixel sits beside a one-pixel
                // iris, that sclera pixel goes pale blue and the iris pixel is the slit, so the eye still reads pale blue round a dark vertical centre
                if (e.irisFillsEye()) {
                    eyeColumns(out, dx, e, e.irisColumns(), 0xffa6d4f8);
                    eyeColumns(out, dx, e, new int[] {e.leftX() + 1, e.rightX()}, 0xff1c2a44);
                } else if (e.scleraColumns().length > 0) {
                    eyeColumns(out, dx, e, e.scleraColumns(), 0xffa6d4f8);
                    eyeColumns(out, dx, e, e.irisColumns(), 0xff1c2a44);
                } else {
                    eyeColumns(out, dx, e, e.irisColumns(), 0xffa6d4f8);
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
            case "diablo_eyes", "diablo_slit", "diablo_glow" -> {
                boolean slit = piece.equals("diablo_slit");
                eyeColumns(out, dx, e, boxColumns(e), slit ? 0xffffcc54 : 0xffb71932);
                int[] iris = e.irisFillsEye() ? new int[] {e.leftX() + 1, e.rightX()} : e.irisColumns();
                eyeColumns(out, dx, e, iris, slit ? 0xff40122a : 0xffffcc54);
                if (piece.equals("diablo_glow")) {
                    for (int x : boxColumns(e)) {
                        put(out, dx, e.row() - 1, x, 0xb0f02330);
                    }
                    put(out, dx, e.row(), e.leftX() - 1, 0xcc911127);
                    put(out, dx, e.row(), e.rightX() + e.width(), 0xcc911127);
                }
            }
            case "souka_eyes" -> {
                // Souka's green irises on a white sclera
                eyeColumns(out, dx, e, e.scleraColumns(), 0xfff7f2ec);
                eyeColumns(out, dx, e, e.irisColumns(), 0xff3fae4c);
            }
            case "souka_eyes_gold" -> {
                // a Dragonewt's yellow-green (Gabiru's) on a human face
                eyeColumns(out, dx, e, e.scleraColumns(), 0xfff7f2ec);
                eyeColumns(out, dx, e, e.irisColumns(), 0xffb6d03a);
            }
            case "souka_eyes_slit" -> {
                // green with a dark slit, drawn like Milim's slit eyes
                if (e.irisFillsEye()) {
                    eyeColumns(out, dx, e, e.irisColumns(), 0xff3fae4c);
                    eyeColumns(out, dx, e, new int[] {e.leftX() + 1, e.rightX()}, 0xff142a16);
                } else if (e.scleraColumns().length > 0) {
                    eyeColumns(out, dx, e, e.scleraColumns(), 0xff3fae4c);
                    eyeColumns(out, dx, e, e.irisColumns(), 0xff142a16);
                } else {
                    eyeColumns(out, dx, e, e.irisColumns(), 0xff3fae4c);
                }
            }
            case "milim_streak", "milim_streak_long", "milim_streak_inner" -> {
                // Milim's thin black streak running down the cheek from the lower eyelid, under the outer pixel of each eye; long: a row more, stepping out; inner: under
                // the inner pixel instead
                int rows = piece.equals("milim_streak_long") ? 3 : 2;
                boolean inner = piece.equals("milim_streak_inner");
                for (int i = 0; i < rows; i++) {
                    int step = i == 2 ? 1 : 0;
                    int y = e.row() + e.height() + i;
                    put(out, dx, y, inner ? e.leftX() + e.width() - 1 : e.leftX() - step, 0xff17151c);
                    put(out, dx, y, inner ? e.rightX() : e.rightX() + e.width() - 1 + step, 0xff17151c);
                }
            }
            case "storm_lines", "storm_short", "storm_wide" -> zigzags(out, dx, map, piece);
            case "frey_gem", "frey_gem_small", "frey_gem_wide" -> gem(out, dx, e, piece);
            case "skeleton_sockets", "wight_lights", "adalmann_flames" -> sockets(out, dx, e, piece);
            case "skeleton_teeth", "skeleton_teeth_double", "skeleton_teeth_gap" -> teeth(out, dx, map.mouth(), piece);
            case "skeleton_nose", "skeleton_nose_split", "skeleton_cracks" -> nose(out, dx, map, piece);
            case "dagruel_strokes", "dagruel_strokes_short", "dagruel_strokes_bold" -> strokes(out, dx, map, piece);
            case "treyni_eyes", "treyni_eyes_teal", "treyni_eyes_deep" -> {
                eyeColumns(out, dx, e, e.scleraColumns(), 0xFFF1F4F2);
                eyeColumns(out, dx, e, e.irisColumns(), piece.equals("treyni_eyes") ? 0xFF8FCFE6 : piece.equals("treyni_eyes_teal") ? 0xFF66C2B0 : 0xFF4F9FC0);
            }
            case "treyni_leaf", "treyni_leaf_long", "treyni_leaf_broad" -> leaves(out, dx, e, piece);
            case "ifrit_marks", "ifrit_marks_long", "ifrit_marks_thin" -> ifrit(out, dx, map, piece);
            case "hinata_eyes", "hinata_eyes_sharp", "hinata_eyes_calm" -> hinata(out, dx, map, piece);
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
            case "carrion_stripes", "carrion_stripes_thin" -> {
                // Sweep inward from the temples, tapering the middle stripe to one pixel on the cheek.
                int stripe = 0xff140c08;
                boolean thin = piece.equals("carrion_stripes_thin");
                FaceMap.Mouth m = map.mouth();
                for (boolean left : new boolean[] {true, false}) {
                    int outer = left ? e.leftX() : e.rightX() + e.width() - 1;
                    int inward = left ? 1 : -1;
                    // {columns inward from the eye's outer pixel, row}
                    int[][] marks = thin ? new int[][] {{0, e.row() - 1}, {0, e.row() + e.height() + 1}}
                            : new int[][] {{-1, e.row() - 1}, {0, e.row() - 1}, {-1, e.row() + e.height()}, {0, e.row() + e.height()},
                                    {1, e.row() + e.height() + 1}, {-1, e.row() + e.height() + 2}, {0, e.row() + e.height() + 2}};
                    for (int[] mark : marks) {
                        int x = outer + inward * mark[0];
                        int y = mark[1];
                        boolean inMouth = y >= m.row() && x >= m.x0() && x <= m.x1();
                        if (y > map.hairLine() && !inMouth) {
                            put(out, dx, y, x, stripe);
                        }
                    }
                }
            }
            default -> ApexMasks.paint(out, dx, map, piece);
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
    private static final int ZIGZAG = 0xff9a4131;

    /**
     * Veldora's human-form marks (canon: two thin red-brown zigzag lines under each eye), one pixel a row: two lines per eye one skin pixel apart (the outer one just
     * outside the eye's outer corner, the other under the eye's own columns), each stepping one pixel towards the nose on every other row. {@code storm_lines} runs down
     * to the mouth's row, {@code storm_wide} is the same two lines with the outer one carried on down to the chin, {@code storm_short} is one line two rows long. The mouth's own pixels stay clear.
     */
    private static void zigzags(int[] out, int dx, FaceMap map, String piece) {
        FaceMap.Eyes e = map.eyes();
        FaceMap.Mouth m = map.mouth();
        int top = e.row() + e.height();
        int last = Math.min(7, piece.equals("storm_wide") ? 7 : m.row());
        int rows = piece.equals("storm_short") ? 2 : piece.equals("storm_wide") ? 3 : 8;
        for (boolean left : new boolean[] {true, false}) {
            int outward = left ? -1 : 1;
            int outer = left ? e.leftX() : e.rightX() + e.width() - 1;
            int edge = outer + outward;
            int first = edge >= 0 && edge <= 7 ? edge : outer;
            int[] bases = piece.equals("storm_short") ? new int[] {first - outward * 2} : new int[] {first, first - outward * 2};
            for (int i = 0; i < rows && top + i <= last; i++) {
                int y = top + i;
                for (int b = 0; b < bases.length; b++) {
                    int base = bases[b];
                    if (b > 0 && y > m.row()) {
                        continue;
                    }
                    int x = base - outward * (piece.equals("storm_short") ? -(i % 2) : i % 2);
                    boolean inMouth = y >= m.row() && x >= m.x0() && x <= m.x1();
                    if (!inMouth && y > map.hairLine()) {
                        put(out, dx, y, x, ZIGZAG);
                    }
                }
            }
        }
    }

    private static final int BONE = 0xFFE8DFC8;
    private static final int BONE_SHADE = 0xFFB7AB92;
    private static final int HOLLOW = 0xFF1B1618;

    /** The columns midway between the eyes: the face's nasal columns (the left one first). */
    private static int nasal(FaceMap.Eyes e) {
        return (e.leftX() + e.rightX() + e.width() - 1) / 2;
    }

    /**
     * A skull's hollow eye sockets over the skin's eyes: every eye column, from one row above the eye's row to its last row, in deep violet-black. {@code wight_lights} puts a small cyan
     * light in the iris column of each (canon: the Wight King's, in combat); {@code adalmann_flames} two small irregular cyan-blue flame lights (Adalmann's), the right one a row higher.
     */
    private static void sockets(int[] out, int dx, FaceMap.Eyes e, String piece) {
        for (int x : boxColumns(e)) {
            for (int y = e.row() - 1; y < e.row() + e.height(); y++) {
                put(out, dx, y, x, HOLLOW);
            }
        }
        int[] iris = e.irisColumns();
        if (piece.equals("wight_lights")) {
            for (int x : iris) {
                put(out, dx, e.row(), x, 0xFF7FE8FF);
            }
        } else if (piece.equals("adalmann_flames")) {
            for (int i = 0; i < iris.length; i++) {
                boolean right = i >= iris.length / 2;
                put(out, dx, e.row() + (right ? -1 : 0), iris[i], 0xFF3A9CE0);
                put(out, dx, e.row() + (right ? 0 : -1), iris[i], 0xFFB5F0FF);
            }
        }
    }

    /**
     * A skull's exposed teeth on the mouth: a row of bone-coloured teeth with dark gaps, two pixels wider than the mouth each side ({@code skeleton_teeth}); two staggered rows
     * (Adalmann's, {@code skeleton_teeth_double}); or the jaw open, one row of teeth over a dark gap ({@code skeleton_teeth_gap}).
     */
    private static void teeth(int[] out, int dx, FaceMap.Mouth m, String piece) {
        int from = m.x0() - 2;
        int to = m.x1() + 2;
        for (int x = from; x <= to; x++) {
            int i = x - from;
            boolean gap = i % 3 == 1;
            switch (piece) {
                case "skeleton_teeth" -> put(out, dx, m.row(), x, gap ? BONE_SHADE : BONE);
                case "skeleton_teeth_double" -> {
                    put(out, dx, m.row(), x, gap ? BONE_SHADE : BONE);
                    put(out, dx, m.row() + 1, x, (i + 1) % 3 == 1 ? BONE_SHADE : BONE);
                }
                default -> {
                    if (x >= m.x0() - 1 && x <= m.x1() + 1) {
                        put(out, dx, m.row(), x, BONE);
                        put(out, dx, m.row() + 1, x, HOLLOW);
                    }
                }
            }
        }
    }

    /**
     * The skull's nose: the open nasal cavity, two dark pixels under the eyes' row between them, with the bone of the bridge above them; {@code skeleton_nose_split} a split opening (Adalmann's), one dark slit each side of a
     * bone bridge; {@code skeleton_cracks} the open cavity and fine cracks down the sides of the skull.
     */
    private static void nose(int[] out, int dx, FaceMap map, String piece) {
        FaceMap.Eyes e = map.eyes();
        int ny = Math.min(7, e.row() + e.height());
        int mid = nasal(e);
        if (piece.equals("skeleton_nose_split")) {
            put(out, dx, ny, mid - 1, HOLLOW);
            put(out, dx, ny, mid + 2, HOLLOW);
            put(out, dx, ny - 1, mid, BONE_SHADE);
            put(out, dx, ny - 1, mid + 1, BONE_SHADE);
            return;
        }
        put(out, dx, ny, mid, HOLLOW);
        put(out, dx, ny, mid + 1, HOLLOW);
        put(out, dx, ny - 1, mid, BONE);
        put(out, dx, ny - 1, mid + 1, BONE);
        if (piece.equals("skeleton_cracks")) {
            int[][] crack = {{0, -1}, {0, 0}, {1, 1}, {0, 2}};
            for (int[] c : crack) {
                int y = e.row() + c[1];
                if (y > map.hairLine()) {
                    put(out, dx, y, c[0], 0xFF6E6455);
                    put(out, dx, y, 7 - c[0], 0xFF6E6455);
                }
            }
        }
    }

    /**
     * Dagruel's face marks (canon): three narrow dark tapered strokes, one down the middle of the forehead and one under each eye running down and slightly outward, and dark outlines
     * along the lower eyelids. {@code dagruel_strokes_short} one pixel shorter, {@code dagruel_strokes_bold} the strokes and lids one pixel longer.
     */
    private static void strokes(int[] out, int dx, FaceMap map, String piece) {
        FaceMap.Eyes e = map.eyes();
        FaceMap.Mouth m = map.mouth();
        int dark = 0xFF2C2430;
        int soft = 0xFF6A5058;
        int ny = e.row() + e.height();
        int len = piece.equals("dagruel_strokes_short") ? 2 : piece.equals("dagruel_strokes_bold") ? 4 : 3;
        // the lower lids: a lighter outline than the strokes, so lid and stroke do not merge into one dark patch
        for (int x : boxColumns(e)) {
            put(out, dx, ny, x, 0xFF5A4048);
        }
        // the forehead stroke: at least three pixels, dark at the top and lighter at its tip
        int mid = nasal(e);
        int forehead = Math.max(3, len);
        for (int i = 1; i <= forehead && e.row() - i > map.hairLine(); i++) {
            put(out, dx, e.row() - i, mid, i == forehead ? soft : dark);
        }
        // the cheek strokes under each eye, running down and, on the last pixels, outward; a one-pixel gap below the lid when the face has the rows for it
        int gap = ny + 2 + len - 1 <= 7 ? 1 : 0;
        for (boolean left : new boolean[] {true, false}) {
            int outward = left ? -1 : 1;
            int x = left ? e.leftX() : e.rightX() + e.width() - 1;
            for (int i = 1; i <= len; i++) {
                int sx = x + (i >= 2 ? outward : 0);
                int sy = ny + i + gap;
                boolean inMouth = sy >= m.row() && sx >= m.x0() && sx <= m.x1();
                if (!inMouth) {
                    put(out, dx, sy, sx, i == len ? soft : dark);
                }
            }
        }
    }
    /** Treyni's leaf-like stroke under the outer corner of each eye (canon: one short tapered green stroke): two pixels, darker at the root; long three, broad two columns wide. */
    private static void leaves(int[] out, int dx, FaceMap.Eyes e, String piece) {
        int ny = e.row() + e.height();
        int rows = piece.equals("treyni_leaf_long") ? 3 : 2;
        for (boolean left : new boolean[] {true, false}) {
            int outward = left ? -1 : 1;
            int x = left ? e.leftX() : e.rightX() + e.width() - 1;
            for (int i = 0; i < rows; i++) {
                int px = x + (i == rows - 1 ? outward : 0);
                put(out, dx, ny + i, px, i == rows - 1 ? 0xFF86C26A : 0xFF4F9A4A);
                if (piece.equals("treyni_leaf_broad") && i == 0) {
                    put(out, dx, ny, x - outward, 0xFF4F9A4A);
                }
            }
        }
    }

    private static final int SOOT = 0xff1c1416;
    private static final int EMBER_EYE = 0xffe0281c;

    /**
     * Ifrit's face (canon): black surrounds round the eyes that run on into sharp dark streaks down the cheeks, the eye centres red. {@code ifrit_marks}: the lid above,
     * the outer corner and the row below each eye, a streak two rows down and out from the outer corner, red irises; {@code ifrit_marks_long}: the streak runs four rows,
     * to the jaw; {@code ifrit_marks_thin}: only the lid line and the streaks, the eyes left as the skin has them. Never over the mouth or the hair.
     */
    private static void ifrit(int[] out, int dx, FaceMap map, String piece) {
        FaceMap.Eyes e = map.eyes();
        FaceMap.Mouth m = map.mouth();
        boolean thin = piece.equals("ifrit_marks_thin");
        int streak = piece.equals("ifrit_marks_long") ? 4 : thin ? 3 : 2;
        java.util.function.BiConsumer<Integer, Integer> soot = (x, y) -> {
            boolean inMouth = y >= m.row() && x >= m.x0() && x <= m.x1();
            if (!inMouth && y > map.hairLine()) {
                put(out, dx, y, x, SOOT);
            }
        };
        for (boolean left : new boolean[] {true, false}) {
            int outward = left ? -1 : 1;
            int inner = left ? e.leftX() + e.width() - 1 : e.rightX();
            int outer = left ? e.leftX() : e.rightX() + e.width() - 1;
            for (int x = Math.min(inner, outer); x <= Math.max(inner, outer); x++) {
                soot.accept(x, e.row() - 1);
                if (!thin) {
                    soot.accept(x, e.row() + e.height());
                }
            }
            soot.accept(outer + outward, e.row() - 1);
            if (!thin) {
                for (int y = e.row(); y < e.row() + e.height(); y++) {
                    soot.accept(outer + outward, y);
                }
            }
            // the streak: from under the outer corner, down, stepping outward every other row
            for (int i = 0; i < streak; i++) {
                soot.accept(outer + outward * ((i + 1) / 2), e.row() + e.height() + (thin ? i : i + 1));
            }
        }
        if (!thin) {
            eyeColumns(out, dx, e, e.irisColumns(), EMBER_EYE);
        }
    }

    /**
     * Hinata Sakaguchi's eyes (canon: narrow, angular, pale violet-blue irises with darker centres and upper rims, white sclera, no glow). {@code hinata_eyes}: the iris
     * with its darker upper row on a two-row eye, and a thin dark lid line over each eye; {@code hinata_eyes_sharp}: the lid runs one pixel past the outer corner and lifts,
     * the angular look; {@code hinata_eyes_calm}: the irises a shade bluer (the wiki calls them blue), no lid line.
     */
    private static void hinata(int[] out, int dx, FaceMap map, String piece) {
        FaceMap.Eyes e = map.eyes();
        boolean calm = piece.equals("hinata_eyes_calm");
        int pale = calm ? 0xff94a8ec : 0xffa29ce8;
        int rim = calm ? 0xff4c62b0 : 0xff5a4ea8;
        eyeColumns(out, dx, e, e.scleraColumns(), 0xfff8f6f4);
        for (int x : e.irisColumns()) {
            for (int y = e.row(); y < e.row() + e.height(); y++) {
                put(out, dx, y, x, e.height() > 1 && y == e.row() ? rim : e.height() > 1 ? pale : 0xff8a82d8);
            }
        }
        if (calm) {
            return;
        }
        int lid = 0xff2a2236;
        for (boolean left : new boolean[] {true, false}) {
            int outward = left ? -1 : 1;
            int outer = left ? e.leftX() : e.rightX() + e.width() - 1;
            int inner = left ? e.leftX() + e.width() - 1 : e.rightX();
            for (int x = Math.min(inner, outer); x <= Math.max(inner, outer); x++) {
                if (e.row() - 1 > map.hairLine()) {
                    put(out, dx, e.row() - 1, x, lid);
                }
            }
            if (piece.equals("hinata_eyes_sharp") && e.row() - 1 > map.hairLine()) {
                put(out, dx, e.row() - 1, outer + outward, lid);
                if (e.row() - 2 > map.hairLine()) {
                    put(out, dx, e.row() - 2, outer + 2 * outward, lid);
                }
            }
        }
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

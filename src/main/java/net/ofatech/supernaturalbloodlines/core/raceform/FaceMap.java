package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;

/**
 * What is on a skin's face, found once from the 8x8 head front (skin pixels x 8 to 15, y 8 to 15) and the hat overlay front (x 40 to 47, same rows), all in face
 * coordinates 0 to 7: the two eyes (which pixel is the white and which the iris), the mouth, brows if there are any, the lowest row the hair covers, the skin tone,
 * and where the overlay covers the face. A skin that gives nothing clear falls back to Steve's positions ({@link #STEVE}, with {@code found} false), so a mark is
 * never lost, only left where Steve's would be. Pure: ARGB ints in, a record out.
 */
public record FaceMap(Eyes eyes, Mouth mouth, Optional<Brows> brows, int hairLine, int skin, boolean eyesOnOverlay, boolean hatHair, long covered) {
    /**
     * @param row the face row of both eyes; {@code leftX} and {@code rightX} the leftmost pixel of each eye; {@code width} one or two pixels
     * @param leftSclera the pixel of the left eye that is white (or just the outer one when both are dark), -1 for a one-pixel eye; {@code leftIris} its dark pixel
     * @param height how many rows tall the eyes are, 1 or 2, from {@code row} down
     */
    public record Eyes(boolean found, int row, int leftX, int rightX, int width, int leftSclera, int leftIris, int rightIris, int rightSclera, int height) {
        /** Whether the iris is as wide as the eye: a two-pixel eye with no sclera pixel (the player said so with Face fit; the finder always finds a sclera pixel). */
        public boolean irisFillsEye() {
            return width == 2 && leftSclera < 0;
        }

        /** The face columns of the iris pixels of one eye (both pixels when the iris fills it). */
        public int[] irisColumns(boolean left) {
            int x = left ? leftX : rightX;
            if (irisFillsEye()) {
                return new int[] {x, x + 1};
            }
            int iris = left ? leftIris : rightIris;
            return iris < 0 ? new int[0] : new int[] {iris};
        }

        /** The face columns of the sclera pixels of one eye: none for a one-pixel eye or when the iris fills the eye. */
        public int[] scleraColumns(boolean left) {
            int sclera = left ? leftSclera : rightSclera;
            return sclera < 0 ? new int[0] : new int[] {sclera};
        }

        /** The face columns of the iris pixels of both eyes, left eye first. */
        public int[] irisColumns() {
            return both(irisColumns(true), irisColumns(false));
        }

        /** The face columns of the sclera pixels of both eyes, left eye first. */
        public int[] scleraColumns() {
            return both(scleraColumns(true), scleraColumns(false));
        }

        private static int[] both(int[] a, int[] b) {
            int[] out = java.util.Arrays.copyOf(a, a.length + b.length);
            System.arraycopy(b, 0, out, a.length, b.length);
            return out;
        }
    }
    /** @param x0 the leftmost and {@code x1} the rightmost pixel of the mouth on its row */
    public record Mouth(boolean found, int row, int x0, int x1) {
    }

    public record Brows(int row, int leftX, int width) {
    }

    private static final int OPAQUE = 128;
    private static final int SKIN_D = 40;
    private static final int SKIN_CLUSTER = 16;
    private static final int HAIR_D = 48;
    private static final int HAIR_EYE_D = 40;
    private static final int MOUTH_D = 30;
    private static final int STEVE_EYE_ROW = 4;

    public static final FaceMap STEVE = new FaceMap(new Eyes(false, STEVE_EYE_ROW, 1, 5, 2, 1, 2, 5, 6, 1), new Mouth(false, 6, 3, 4), Optional.empty(), -1, 0xFFC69679, false, false, 0L);

    public boolean covered(int x, int y) {
        return x >= 0 && x < 8 && y >= 0 && y < 8 && (covered >>> (y * 8 + x) & 1L) != 0;
    }

    // ---- finding ------------------------------------------------------------------------------------------------------------------------------

    private static int dist2(int a, int b) {
        int dr = (a >> 16 & 0xFF) - (b >> 16 & 0xFF);
        int dg = (a >> 8 & 0xFF) - (b >> 8 & 0xFF);
        int db = (a & 0xFF) - (b & 0xFF);
        return dr * dr + dg * dg + db * db;
    }

    private static boolean near(int a, int b, int d) {
        return dist2(a, b) <= d * d;
    }

    private static int lum(int c) {
        return (299 * (c >> 16 & 0xFF) + 587 * (c >> 8 & 0xFF) + 114 * (c & 0xFF)) / 1000;
    }

    /** The colour most pixels of the given rows are near (the first such pixel's own colour); {@code from <= y <= to}. */
    private static int dominant(int[] px, int from, int to, int d) {
        int best = px[from * 8];
        int bestCount = -1;
        for (int y = from; y <= to; y++) {
            for (int x = 0; x < 8; x++) {
                int c = px[y * 8 + x];
                int count = 0;
                for (int yy = from; yy <= to; yy++) {
                    for (int xx = 0; xx < 8; xx++) {
                        if (near(c, px[yy * 8 + xx], d)) {
                            count++;
                        }
                    }
                }
                if (count > bestCount) {
                    bestCount = count;
                    best = c;
                }
            }
        }
        return best;
    }

    private record Run(int x0, int x1) {
        int len() {
            return x1 - x0 + 1;
        }
    }

    private static List<Run> runs(boolean[] row, int from, int to) {
        List<Run> out = new ArrayList<>();
        int start = -1;
        for (int x = from; x <= to + 1; x++) {
            boolean on = x <= to && row[x];
            if (on && start < 0) {
                start = x;
            } else if (!on && start >= 0) {
                out.add(new Run(start, x - 1));
                start = -1;
            }
        }
        return out;
    }

    public static FaceMap of(int[] face, int[] overlay) {
        if (face == null || face.length != 64) {
            return STEVE;
        }
        int[] top = new int[64];
        long covered = 0L;
        boolean overlayOk = overlay != null && overlay.length == 64;
        int hatRowZero = 0;
        for (int i = 0; i < 64; i++) {
            int o = overlayOk ? overlay[i] : 0;
            if ((o >>> 24) >= OPAQUE) {
                top[i] = o | 0xFF000000;
                covered |= 1L << i;
                if (i < 8) {
                    hatRowZero++;
                }
            } else {
                top[i] = face[i] | 0xFF000000;
            }
        }
        int skin = dominant(top, 4, 7, SKIN_CLUSTER);
        int hair = dominant(top, 0, 0, HAIR_D / 2);
        boolean hasHair = !near(hair, skin, SKIN_D);
        int hairLine = -1;
        if (hasHair) {
            for (int y = 0; y < 8; y++) {
                int count = 0;
                for (int x = 0; x < 8; x++) {
                    if (near(top[y * 8 + x], hair, HAIR_D)) {
                        count++;
                    }
                }
                if (count < 4) {
                    break;
                }
                hairLine = y;
            }
        }
        boolean hatHair = hatRowZero >= 4;
        Eyes eyes = findEyes(top, skin, hair, hasHair, hairLine);
        boolean found = eyes.found();
        if (!found) {
            eyes = STEVE.eyes;
        }
        boolean onOverlay = found && eyeCovered(eyes, covered);
        Mouth mouth = findMouth(top, skin, hair, hasHair, eyes.row() + eyes.height());
        if (!mouth.found()) {
            mouth = new Mouth(false, Math.min(7, eyes.row() + eyes.height() + 1), 3, 4);
        }
        Optional<Brows> brows = found && hasHair ? findBrows(top, skin, hair, hairLine, eyes) : Optional.empty();
        return new FaceMap(eyes, mouth, brows, hairLine, skin, onOverlay, hatHair, covered);
    }

    private static boolean eyeCovered(Eyes e, long covered) {
        int total = 0;
        int under = 0;
        for (int x : new int[] {e.leftSclera(), e.leftIris(), e.rightIris(), e.rightSclera()}) {
            if (x >= 0) {
                total++;
                if ((covered >>> (e.row() * 8 + x) & 1L) != 0) {
                    under++;
                }
            }
        }
        return total > 0 && under * 2 >= total;
    }

    private static Eyes findEyes(int[] px, int skin, int hair, boolean hasHair, int hairLine) {
        int first = Math.max(2, hairLine + 1);
        for (int pass = 0; pass < 2; pass++) {
            Run bestLeft = null;
            Run bestRight = null;
            int bestRow = -1;
            long bestScore = Long.MIN_VALUE;
            for (int y = first; y <= 6; y++) {
                boolean[] stands = standsAt(px, y, skin, hair, hasHair, pass);
                List<Run> left = runs(stands, 0, 3);
                List<Run> right = runs(stands, 4, 7);
                for (Run l : left) {
                    for (Run r : right) {
                        if (l.len() > 2 || r.len() != l.len() || r.x0() - l.x1() < 2 || Math.abs(l.x0() + r.x1() - 7) > 1) {
                            continue;
                        }
                        long score = score(px, y, l, r, skin);
                        if (score >= bestScore) {
                            bestScore = score;
                            bestLeft = l;
                            bestRight = r;
                            bestRow = y;
                        }
                    }
                }
            }
            if (bestLeft != null) {
                boolean up = bestRow - 1 >= first && spans(standsAt(px, bestRow - 1, skin, hair, hasHair, pass), bestLeft, bestRight);
                boolean down = bestRow + 1 <= 7 && spans(standsAt(px, bestRow + 1, skin, hair, hasHair, pass), bestLeft, bestRight);
                // a tie between two stacked rows lands on the lower one: the eye is the pair, from the upper row down
                return eyesOf(px, up && !down ? bestRow - 1 : bestRow, bestLeft, bestRight, up || down ? 2 : 1);
            }
        }
        return STEVE.eyes;
    }

    private static boolean[] standsAt(int[] px, int y, int skin, int hair, boolean hasHair, int pass) {
        boolean[] stands = new boolean[8];
        for (int x = 0; x < 8; x++) {
            int c = px[y * 8 + x];
            stands[x] = !near(c, skin, SKIN_D) && (pass == 1 || !hasHair || !near(c, hair, HAIR_EYE_D));
        }
        return stands;
    }

    private static boolean spans(boolean[] stands, Run l, Run r) {
        for (int x = l.x0(); x <= l.x1(); x++) {
            if (!stands[x]) {
                return false;
            }
        }
        for (int x = r.x0(); x <= r.x1(); x++) {
            if (!stands[x]) {
                return false;
            }
        }
        return true;
    }

    private static long score(int[] px, int y, Run l, Run r, int skin) {
        long sum = 0;
        boolean brightLeft = false;
        boolean brightRight = false;
        for (int x = l.x0(); x <= l.x1(); x++) {
            sum += Math.sqrt(dist2(px[y * 8 + x], skin));
            brightLeft |= lum(px[y * 8 + x]) >= lum(skin) + 40;
        }
        for (int x = r.x0(); x <= r.x1(); x++) {
            sum += Math.sqrt(dist2(px[y * 8 + x], skin));
            brightRight |= lum(px[y * 8 + x]) >= lum(skin) + 40;
        }
        return sum + (brightLeft && brightRight ? 1000 : 0);
    }

    private static Eyes eyesOf(int[] px, int y, Run l, Run r, int height) {
        if (l.len() == 1) {
            return new Eyes(true, y, l.x0(), r.x0(), 1, -1, l.x0(), r.x0(), -1, height);
        }
        int lw = whiter(px, y, l.x0(), l.x1());
        int rw = whiter(px, y, r.x1(), r.x0());
        int li = lw == l.x0() ? l.x1() : l.x0();
        int ri = rw == r.x0() ? r.x1() : r.x0();
        return new Eyes(true, y, l.x0(), r.x0(), 2, lw, li, ri, rw, height);
    }

    /** Of two pixels, the one that is clearly brighter, else the outer one ({@code outer} first). */
    private static int whiter(int[] px, int y, int outer, int inner) {
        int a = lum(px[y * 8 + outer]);
        int b = lum(px[y * 8 + inner]);
        return b - a > 40 ? inner : outer;
    }

    private static Mouth findMouth(int[] px, int skin, int hair, boolean hasHair, int fromRow) {
        Mouth best = null;
        long bestScore = 0;
        for (int y = Math.max(0, fromRow); y <= 7; y++) {
            boolean[] stands = new boolean[8];
            for (int x = 0; x < 8; x++) {
                int c = px[y * 8 + x];
                stands[x] = !near(c, skin, MOUTH_D) && (!hasHair || !near(c, hair, HAIR_EYE_D));
            }
            for (Run run : runs(stands, 0, 7)) {
                if (run.len() > 6 || Math.abs(run.x0() + run.x1() - 7) > 4) {
                    continue;
                }
                long sum = 0;
                for (int x = run.x0(); x <= run.x1(); x++) {
                    sum += (long) Math.sqrt(dist2(px[y * 8 + x], skin));
                }
                if (sum > bestScore) {
                    bestScore = sum;
                    best = new Mouth(true, y, run.x0(), run.x1());
                }
            }
        }
        return best == null ? new Mouth(false, 0, 3, 4) : best;
    }

    private static Optional<Brows> findBrows(int[] px, int skin, int hair, int hairLine, Eyes eyes) {
        for (int y = eyes.row() - 1; y >= Math.max(hairLine + 1, eyes.row() - 2); y--) {
            boolean[] stands = new boolean[8];
            for (int x = 1; x < 7; x++) {
                int c = px[y * 8 + x];
                stands[x] = !near(c, skin, SKIN_D) && near(c, hair, HAIR_EYE_D);
            }
            for (Run l : runs(stands, 1, 3)) {
                for (Run r : runs(stands, 4, 6)) {
                    if (l.len() == r.len() && r.x0() - l.x1() >= 2) {
                        return Optional.of(new Brows(y, l.x0(), l.len()));
                    }
                }
            }
        }
        return Optional.empty();
    }

    // ---- nudging ------------------------------------------------------------------------------------------------------------------------------

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** This map with the player's nudges applied: the eyes, the mouth and the hair line moved, kept on the face. */
    public FaceMap fitted(FaceFit f) {
        if (f == null || f.isAuto()) {
            return this;
        }
        FaceFit fit = f.sanitized();
        int w = fit.eyeWidth() == 0 ? eyes.width() : fit.eyeWidth();
        int[] left = eye(eyes.leftX(), eyes.leftIris(), eyes.width(), w, true);
        int[] right = eye(eyes.rightX(), eyes.rightIris(), eyes.width(), w, false);
        w = left[1];
        if (right[1] != w) {
            w = 1;
            left = eye(eyes.leftX(), eyes.leftIris(), eyes.width(), 1, true);
            right = eye(eyes.rightX(), eyes.rightIris(), eyes.width(), 1, false);
        }
        int g = fit.gap();
        int newL;
        int newR;
        while (true) {
            newL = clamp(left[0] - g + fit.leftDx(), 0, 8 - w);
            newR = clamp(right[0] + g + fit.rightDx(), 0, 8 - w);
            if (newL + w <= newR || g == 0) {
                break;
            }
            g += g < 0 ? 1 : -1;
        }
        if (newL + w > newR) {
            newR = Math.min(8 - w, newL + w);
            newL = Math.min(newL, newR - w);
        }
        int h = fit.eyeHeight() == 0 ? eyes.height() : fit.eyeHeight();
        int row = clamp(eyes.row() + fit.eyeRow(), 0, 8 - h);
        int li = newL + left[2];
        int ri = newR + right[2];
        Eyes moved = irisOf(new Eyes(eyes.found(), row, newL, newR, w, w == 2 ? newL + 1 - left[2] : -1, li, ri, w == 2 ? newR + 1 - right[2] : -1, h), fit);
        int mx = clamp(fit.mouthX(), -mouth.x0(), 7 - mouth.x1());
        Mouth mouthMoved = new Mouth(mouth.found(), clamp(mouth.row() + fit.mouthRow(), 0, 7), mouth.x0() + mx, mouth.x1() + mx);
        return new FaceMap(moved, mouthMoved, brows, clamp(hairLine + fit.hairRow(), -1, 7), skin, eyesOnOverlay, hatHair, covered);
    }

    /**
     * The player's say on which part of a two-pixel eye is the iris. Centre, or an iris two pixels wide, makes the whole eye iris (no sclera); inner or outer puts the
     * one-pixel iris on that side (the inner pixel is the one nearer the nose) and the other pixel is the sclera. Automatic leaves what was found; a one-pixel eye has
     * no sclera to choose.
     */
    private static Eyes irisOf(Eyes e, FaceFit fit) {
        if (e.width() != 2 || fit.irisSide() == FaceFit.IRIS_AUTO && fit.irisWidth() == 0) {
            return e;
        }
        if (fit.irisSide() == FaceFit.IRIS_CENTRE || fit.irisWidth() == 2) {
            return new Eyes(e.found(), e.row(), e.leftX(), e.rightX(), 2, -1, e.leftIris(), e.rightIris(), -1, e.height());
        }
        boolean inner = fit.irisSide() == FaceFit.IRIS_AUTO ? e.leftIris() == e.leftX() + 1 : fit.irisSide() == FaceFit.IRIS_INNER;
        int li = inner ? e.leftX() + 1 : e.leftX();
        int ls = inner ? e.leftX() : e.leftX() + 1;
        int ri = inner ? e.rightX() : e.rightX() + 1;
        int rs = inner ? e.rightX() + 1 : e.rightX();
        return new Eyes(e.found(), e.row(), e.leftX(), e.rightX(), 2, ls, li, ri, rs, e.height());
    }

    /** One eye as {start, width, iris offset} after its width is changed to {@code to}: narrowing keeps the iris pixel, widening adds the white on the outside. */
    private static int[] eye(int start, int iris, int from, int to, boolean isLeft) {
        if (to == from) {
            return new int[] {start, from, iris - start};
        }
        if (to == 1) {
            return new int[] {iris, 1, 0};
        }
        int outer = isLeft ? iris - 1 : iris + 1;
        if (outer < 0 || outer > 7) {
            return new int[] {iris, 1, 0};
        }
        return isLeft ? new int[] {outer, 2, 1} : new int[] {iris, 2, 0};
    }
}

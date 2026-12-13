package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * A vampire's eyes: the player's own eye colour, lit, or a darker version of it, or a werewolf rank's colour, instead of Vampirism's red pictures, painted in one of the
 * {@link EyeStyle}s. The pixels are the iris and sclera pixels of the skin (found as {@link FaceMap}, Face fit applied); the colour is the colour the skin has on its
 * iris (or at 45% brightness with the same hue, for dark). The result is a 64x64 mask in the skin's layout for the head's front face or, when the hat layer covers
 * the eyes, the hat layer's. The style and the colour are kept in Vampirism's own eye number ({@code style * 2 + dark}). Pure: ARGB ints in, ARGB ints out.
 */
public final class VampireEyes {
    public static final int OWN = 0;
    public static final int DARK = 1;
    /** How bright the dark colour is against the eye's own colour, in percent. */
    public static final int DARK_PERCENT = 45;
    /** No rank colour: the eyes are the skin's own. */
    public static final int NO_RANK = -1;
    public static final int WHITE = 0xFFEBEBEB;
    public static final int BLACK = 0xFF000000;

    private static final int SIZE = 64;
    private static final int OVERLAY_DX = 32;

    private VampireEyes() {
    }

    /** The colour a stored eye number means: dark for an odd number below 12, own for everything else. */
    public static int style(int storedEye) {
        return EyeStyle.dark(storedEye) ? DARK : OWN;
    }

    /** The colour at 45% of its brightness, hue and saturation kept (every channel scaled alike); alpha unchanged. */
    public static int darken(int argb) {
        int r = (argb >> 16 & 0xFF) * DARK_PERCENT / 100;
        int g = (argb >> 8 & 0xFF) * DARK_PERCENT / 100;
        int b = (argb & 0xFF) * DARK_PERCENT / 100;
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** The first style (the iris alone) in the own or the dark colour. */
    public static int[] paint(int[] face, int[] hat, FaceMap map, boolean dark, boolean onOverlay) {
        return paint(face, hat, map, EyeStyle.IRIS.store(dark), onOverlay, NO_RANK, NO_RANK);
    }

    /**
     * Which pixels of the eyes a mask holds: all of them, the ones that glow (iris pixels, drawn full bright), the rest (drawn lit like the skin), or all of them with the
     * iris in its glowing colour ({@link #glowColour}), the whole mask lit like the skin; or only the iris pixels in that colour ({@code VAMPIRE_BRIGHT}), drawn full
     * bright over it: a pure vampire's glow, a step below a werewolf's rank glow (its rank colour added full bright on top).
     */
    public enum Layer {
        ALL, BRIGHT, FLAT, VAMPIRE_GLOW, VAMPIRE_BRIGHT
    }

    /** How far a vampire's glowing iris moves its saturation and its brightness towards full, in percent (owner 2026-12-13: 60 read too faint). */
    public static final int GLOW_PERCENT = 80;
    /** The brightest a vampire's glowing iris gets: a step below the rank colours, which are at full brightness (#1821). */
    public static final float GLOW_MAX_BRIGHTNESS = 0.9f;

    /**
     * A pure vampire's glowing iris: the same hue with its saturation and brightness each moved {@link #GLOW_PERCENT} of the way to full, so a dark iris (the owner's
     * dark brown) turns a clear amber-brown instead of adding almost nothing as a full-bright overlay did. Alpha unchanged.
     */
    public static int glowColour(int argb) {
        float[] hsb = net.ofatech.supernaturalbloodlines.core.appearance.FurColours.toHsb(argb & 0xFFFFFF);
        // a grey iris has no hue of its own to saturate (it would turn red): only its brightness goes up
        float s = hsb[1] < 0.05f ? hsb[1] : hsb[1] + (1f - hsb[1]) * GLOW_PERCENT / 100f;
        float b = Math.min(GLOW_MAX_BRIGHTNESS, Math.max(hsb[2], hsb[2] + (1f - hsb[2]) * GLOW_PERCENT / 100f));
        return argb & 0xFF000000 | net.ofatech.supernaturalbloodlines.core.appearance.FurColours.fromHsb(hsb[0], s, b) & 0xFFFFFF;
    }

    public static int[] paint(int[] face, int[] hat, FaceMap map, int stored, boolean onOverlay, int rankCore, int rankRim) {
        return paint(face, hat, map, stored, onOverlay, rankCore, rankRim, Layer.ALL);
    }

    /**
     * The mask of the eyes in the style and colour of the stored eye number {@code stored}. {@code rankCore} an RGB (0 to 0xFFFFFF) paints a werewolf rank's colour in
     * place of the skin's own, with {@code rankRim} as the colour of a coloured sclera (a True Alpha's gold ring); otherwise the skin's own colour is read from the pixel
     * the finder (or Face fit) calls the iris of each row of each eye (the inner pixel of an iris that fills the eye). What is painted, and what glows, is decided per pixel
     * by {@link EyePixel#decide} as if the eyes glow; {@code layer} picks the glowing pixels ({@link Layer#BRIGHT}), the others ({@link Layer#FLAT}) or both. Nothing is drawn
     * where the skin has no pixel.
     */
    public static int[] paint(int[] face, int[] hat, FaceMap map, int stored, boolean onOverlay, int rankCore, int rankRim, Layer layer) {
        return paint(face, hat, map, stored, onOverlay, rankCore, rankRim, layer, NO_RANK, NO_RANK);
    }

    /**
     * The same with odd eyes: {@code oddLeft} and {@code oddRight} (RGB, or {@link #NO_RANK}) are the iris colours of the image-left and image-right eye (Luminous' crimson
     * and sky blue), painted in the chosen style and dark or own brightness, and lit like any iris when the eyes glow. A rank's colour still wins over them.
     */
    public static int[] paint(int[] face, int[] hat, FaceMap map, int stored, boolean onOverlay, int rankCore, int rankRim, Layer layer, int oddLeft, int oddRight) {
        return paint(face, hat, map, stored, onOverlay, rankCore, rankRim, layer, oddLeft, oddRight, NO_RANK);
    }

    /** The same with the player's sclera colour (owner 2026-12-13): {@code scleraRgb} an RGB paints every sclera pixel, the style's too where it leaves the skin; negative keeps the style's. */
    public static int[] paint(int[] face, int[] hat, FaceMap map, int stored, boolean onOverlay, int rankCore, int rankRim, Layer layer, int oddLeft, int oddRight, int scleraRgb) {
        int[] out = new int[SIZE * SIZE];
        if (face == null || face.length != 64) {
            return out;
        }
        EyeStyle style = EyeStyle.of(stored);
        boolean dark = EyeStyle.dark(stored);
        boolean rank = rankCore >= 0;
        FaceMap.Eyes e = map.eyes();
        for (boolean left : new boolean[] {true, false}) {
            int[] iris = e.irisColumns(left);
            int[] sclera = e.scleraColumns(left);
            if (iris.length == 0) {
                continue;
            }
            int colourX = left ? e.leftIris() : e.rightIris();
            for (int y = e.row(); y < e.row() + e.height(); y++) {
                if (y < 0 || y > 7 || colourX < 0 || colourX > 7 || !opaque(face, hat, map, colourX, y)) {
                    continue;
                }
                int own = 0xFF000000 | pixel(face, hat, map, colourX, y);
                int odd = left ? oddLeft : oddRight;
                int main = rank ? 0xFF000000 | rankCore : odd >= 0 ? dark ? darken(0xFF000000 | odd) : 0xFF000000 | odd : dark ? darken(own) : own;
                // the colour of a coloured sclera: a rank's rim (a True Alpha's ring), otherwise the main colour itself
                int ring = rank && rankRim >= 0 ? 0xFF000000 | rankRim : main;
                for (int x : sclera) {
                    EyePixel.Paint paint = scleraRgb >= 0 ? new EyePixel.Paint(0xFF000000 | scleraRgb, false) : EyePixel.decide(style, EyePixel.Role.SCLERA, true, main, ring);
                    put(out, face, hat, map, onOverlay, x, y, paint, layer);
                }
                int pupil = style == EyeStyle.SLIT ? pupilColumn(e, left, iris) : -1;
                for (int x : iris) {
                    boolean isPupil = x == pupil && (iris.length >= 2 || y == e.row() + e.height() - 1);
                    put(out, face, hat, map, onOverlay, x, y, EyePixel.decide(style, isPupil ? EyePixel.Role.PUPIL : EyePixel.Role.IRIS, true, main, ring), layer);
                }
            }
        }
        return out;
    }

    /** The column of the dark pupil of the slit style, or -1 when the iris is a single pixel: the inner pixel of an iris two wide, else (two rows tall) the lower pixel. */
    private static int pupilColumn(FaceMap.Eyes e, boolean left, int[] iris) {
        if (iris.length >= 2) {
            return left ? iris[iris.length - 1] : iris[0];
        }
        return e.height() >= 2 ? iris[0] : -1;
    }

    private static void put(int[] out, int[] face, int[] hat, FaceMap map, boolean onOverlay, int x, int y, EyePixel.Paint paint, Layer layer) {
        if (paint.argb() == 0 || (layer == Layer.BRIGHT || layer == Layer.VAMPIRE_BRIGHT) && !paint.bright() || layer == Layer.FLAT && paint.bright()) {
            return;
        }
        if (x < 0 || x > 7 || y < 0 || y > 7 || !opaque(face, hat, map, x, y)) {
            return;
        }
        out[(8 + y) * SIZE + 8 + (onOverlay ? OVERLAY_DX : 0) + x] = (layer == Layer.VAMPIRE_GLOW || layer == Layer.VAMPIRE_BRIGHT) && paint.bright() ? glowColour(paint.argb()) : paint.argb();
    }

    private static int pixel(int[] face, int[] hat, FaceMap map, int x, int y) {
        return hat != null && hat.length == 64 && map.covered(x, y) ? hat[y * 8 + x] : face[y * 8 + x];
    }

    private static boolean opaque(int[] face, int[] hat, FaceMap map, int x, int y) {
        return pixel(face, hat, map, x, y) >>> 24 != 0;
    }
}

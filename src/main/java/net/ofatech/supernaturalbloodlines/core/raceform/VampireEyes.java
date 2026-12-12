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
     * The mask of the eyes in the style and colour of the stored eye number {@code stored}. {@code rankCore} an RGB (0 to 0xFFFFFF) paints a werewolf rank's colour in
     * place of the skin's own, with {@code rankRim} as the ring colour where a style colours the sclera (a True Alpha's gold ring); otherwise the skin's own colour is
     * read from the pixel the finder (or Face fit) calls the iris of each row of each eye (the inner pixel of an iris that fills the eye). Nothing is drawn where the skin has no pixel.
     */
    public static int[] paint(int[] face, int[] hat, FaceMap map, int stored, boolean onOverlay, int rankCore, int rankRim) {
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
                int main = rank ? 0xFF000000 | rankCore : dark ? darken(own) : own;
                // the ring: a rank's rim, otherwise the main colour itself
                int ring = rank && rankRim >= 0 ? 0xFF000000 | rankRim : main;
                int irisColour;
                int scleraColour;
                switch (style) {
                    case IRIS_WHITE -> {
                        irisColour = main;
                        scleraColour = WHITE;
                    }
                    case IRIS_DARK -> {
                        irisColour = main;
                        scleraColour = BLACK;
                    }
                    case WHITE_IRIS -> {
                        irisColour = WHITE;
                        scleraColour = ring;
                    }
                    case FULL -> {
                        irisColour = main;
                        scleraColour = ring;
                    }
                    case SLIT -> {
                        irisColour = sclera.length == 0 ? main : BLACK;
                        scleraColour = ring;
                    }
                    default -> {
                        irisColour = main;
                        // the sclera stays the skin's, except that a rank's ring shows on it
                        scleraColour = rank && ring != main ? ring : 0;
                    }
                }
                for (int x : sclera) {
                    put(out, face, hat, map, onOverlay, x, y, scleraColour);
                }
                for (int x : iris) {
                    put(out, face, hat, map, onOverlay, x, y, irisColour);
                }
            }
        }
        return out;
    }

    private static int pixel(int[] face, int[] hat, FaceMap map, int x, int y) {
        return hat != null && hat.length == 64 && map.covered(x, y) ? hat[y * 8 + x] : face[y * 8 + x];
    }

    private static boolean opaque(int[] face, int[] hat, FaceMap map, int x, int y) {
        return pixel(face, hat, map, x, y) >>> 24 != 0;
    }

    private static void put(int[] out, int[] face, int[] hat, FaceMap map, boolean onOverlay, int x, int y, int argb) {
        if (argb == 0 || x < 0 || x > 7 || y < 0 || y > 7 || !opaque(face, hat, map, x, y)) {
            return;
        }
        out[(8 + y) * SIZE + 8 + (onOverlay ? OVERLAY_DX : 0) + x] = argb;
    }
}

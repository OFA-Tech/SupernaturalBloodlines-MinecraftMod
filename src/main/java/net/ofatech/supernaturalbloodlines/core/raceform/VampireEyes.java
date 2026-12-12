package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * A vampire's eyes: the player's own eye colour, lit, or a darker version of it, instead of Vampirism's red pictures. The eye pixels are the iris pixels of the skin
 * (found as {@link FaceMap}); each is drawn in the colour the skin has there, or, for the dark style, that colour at 45% brightness with the same hue. The result is a 64x64
 * mask in the skin's layout for the head's front face or, when the hat layer covers the eyes, the hat layer's. The style is kept in Vampirism's own eye number (0 own,
 * 1 dark; any other number Vampirism may have stored reads as own). Pure: ARGB ints in, ARGB ints out.
 */
public final class VampireEyes {
    public static final int OWN = 0;
    public static final int DARK = 1;
    /** How bright the dark style is against the eye's own colour, in percent. */
    public static final int DARK_PERCENT = 45;

    private static final int SIZE = 64;
    private static final int OVERLAY_DX = 32;

    private VampireEyes() {
    }

    /** The style a stored eye number means: dark for 1, own for everything else. */
    public static int style(int storedEye) {
        return storedEye == DARK ? DARK : OWN;
    }

    /** The colour at 45% of its brightness, hue and saturation kept (every channel scaled alike); alpha unchanged. */
    public static int darken(int argb) {
        int r = (argb >> 16 & 0xFF) * DARK_PERCENT / 100;
        int g = (argb >> 8 & 0xFF) * DARK_PERCENT / 100;
        int b = (argb & 0xFF) * DARK_PERCENT / 100;
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }

    /**
     * The mask of the eyes: the iris pixels in the colour {@code face} (the 8x8 head front, or {@code hat} where the hat covers the pixel) has there, darkened when
     * {@code dark}. Nothing is drawn where the pixel is not opaque.
     */
    public static int[] paint(int[] face, int[] hat, FaceMap map, boolean dark, boolean onOverlay) {
        return paint(face, hat, map, dark, onOverlay, NO_RANK, NO_RANK);
    }

    /** No rank colour: the eyes are the skin's own. */
    public static final int NO_RANK = -1;

    /**
     * The same, in a werewolf rank's colour when {@code rankCore} is an RGB (0 to 0xFFFFFF): the iris pixels take {@code rankCore} and, where the rank has a ring
     * ({@code rankRim} differs from the core), the sclera pixels round them take {@code rankRim}. Used when a werewolf-like chooses Glowing ({@link EyeLight}).
     */
    public static int[] paint(int[] face, int[] hat, FaceMap map, boolean dark, boolean onOverlay, int rankCore, int rankRim) {
        int[] out = new int[SIZE * SIZE];
        if (face == null || face.length != 64) {
            return out;
        }
        FaceMap.Eyes e = map.eyes();
        if (rankCore >= 0 && rankRim >= 0 && rankRim != rankCore) {
            for (int x : new int[] {e.leftSclera(), e.rightSclera()}) {
                for (int y = e.row(); y < e.row() + e.height(); y++) {
                    if (x >= 0 && x <= 7 && y >= 0 && y <= 7 && opaque(face, hat, map, x, y)) {
                        out[(8 + y) * SIZE + 8 + (onOverlay ? OVERLAY_DX : 0) + x] = 0xFF000000 | rankRim;
                    }
                }
            }
        }
        for (int x : new int[] {e.leftIris(), e.rightIris()}) {
            for (int y = e.row(); y < e.row() + e.height(); y++) {
                if (x < 0 || x > 7 || y < 0 || y > 7) {
                    continue;
                }
                int argb = hat != null && hat.length == 64 && map.covered(x, y) ? hat[y * 8 + x] : face[y * 8 + x];
                if (argb >>> 24 == 0) {
                    continue;
                }
                int own = 0xFF000000 | argb;
                out[(8 + y) * SIZE + 8 + (onOverlay ? OVERLAY_DX : 0) + x] = rankCore >= 0 ? 0xFF000000 | rankCore : dark ? darken(own) : own;
            }
        }
        return out;
    }

    private static boolean opaque(int[] face, int[] hat, FaceMap map, int x, int y) {
        int argb = hat != null && hat.length == 64 && map.covered(x, y) ? hat[y * 8 + x] : face[y * 8 + x];
        return argb >>> 24 != 0;
    }
}

package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * The player's own hair in another colour: a 64x64 mask the size of the skin that paints the hair pixels of the head and the hat layer, each by its light or dark
 * against the hair's own average, onto the chosen colour. The light and dark detail stays, the colour changes. Pixels of the face's skin tone are left alone, and so is
 * everything on the front of the head below the hair line (the eyes, the brows, the mouth) but the locks that hang down beside the face. Nothing is drawn where there is no hair. Pure.
 */
public final class HairRecolour {
    private static final int SKIN_NEAR = 40;
    private static final float MIN_LIGHT = 0.35f;
    private static final float MAX_LIGHT = 1.8f;

    private HairRecolour() {
    }

    /** The head's faces in the skin: {x0, y0, x1, y1, front}; the underside is never seen, and the hat layer is the same faces 32 pixels on. */
    private static final int[][] FACES = {{8, 0, 16, 8, 0}, {0, 8, 8, 16, 0}, {8, 8, 16, 16, 1}, {16, 8, 24, 16, 0}, {24, 8, 32, 16, 0}};

    private record Sample(int red, int green, int blue, int count) {
    }

    public static int average(int[] skin, FaceMap map) {
        Sample s = sample(skin, map);
        return s.count == 0 ? Tint.NONE : (s.red / s.count << 16) | (s.green / s.count << 8) | s.blue / s.count;
    }

    private static Sample sample(int[] skin, FaceMap map) {
        int red = 0, green = 0, blue = 0;
        int count = 0;
        for (int layer = 0; layer < 2; layer++) {
            for (int[] f : FACES) {
                for (int y = f[1]; y < f[3]; y++) {
                    for (int x = f[0]; x < f[2]; x++) {
                        int c = skin[y * 64 + x + layer * 32];
                        if (isHair(c, map, belowLine(f, x, y, map))) {
                            red += c >> 16 & 255;
                            green += c >> 8 & 255;
                            blue += c & 255;
                            count++;
                        }
                    }
                }
            }
        }
        return new Sample(red, green, blue, count);
    }

    /** The mask for a skin ({@code skin}: 64x64 ARGB, row by row) and a colour (0xrrggbb): ARGB, transparent where no hair is painted. */
    public static int[] mask(int[] skin, FaceMap map, int rgb) {
        int[] out = new int[64 * 64];
        Sample s = sample(skin, map);
        if (s.count == 0) {
            return out;
        }
        float mean = Math.max(1f, (0.299f * s.red + 0.587f * s.green + 0.114f * s.blue) / s.count);
        for (int layer = 0; layer < 2; layer++) {
            for (int[] f : FACES) {
                for (int y = f[1]; y < f[3]; y++) {
                    for (int x = f[0]; x < f[2]; x++) {
                        int i = y * 64 + x + layer * 32;
                        if (isHair(skin[i], map, belowLine(f, x, y, map))) {
                            float k = Math.max(MIN_LIGHT, Math.min(MAX_LIGHT, luma(skin[i]) / mean));
                            out[i] = 0xFF000000 | channel(rgb >> 16 & 0xFF, k) << 16 | channel(rgb >> 8 & 0xFF, k) << 8 | channel(rgb & 0xFF, k);
                        }
                    }
                }
            }
        }
        return out;
    }

    /** On the front of the head, below the hair line: the face, except its two outer columns, where the locks beside the face hang down. */
    private static boolean belowLine(int[] f, int x, int y, FaceMap map) {
        return f[4] == 1 && y - f[1] > map.hairLine() && x != f[0] && x != f[2] - 1;
    }

    private static boolean isHair(int argb, FaceMap map, boolean belowHairLineOnFront) {
        return !belowHairLineOnFront && argb >>> 24 >= 0x80 && distance(argb, map.skin()) > SKIN_NEAR;
    }

    private static int channel(int c, float k) {
        return Math.max(0, Math.min(255, Math.round(c * k)));
    }

    private static float luma(int argb) {
        return 0.299f * (argb >> 16 & 0xFF) + 0.587f * (argb >> 8 & 0xFF) + 0.114f * (argb & 0xFF);
    }

    private static int distance(int a, int b) {
        return Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF)) + Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF)) + Math.abs((a & 0xFF) - (b & 0xFF));
    }
}

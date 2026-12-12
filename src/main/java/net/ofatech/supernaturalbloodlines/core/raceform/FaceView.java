package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.List;

/**
 * The player's head front as the Face fit preview shows it: 8x8 ARGB pixels of what is drawn there now (the skin's face, its hat layer, our marks and Vampirism's
 * eyes and fangs, each where the player's fit puts it) and the fitted map for the outlines of the eyes, mouth and hair line. Pure.
 */
public record FaceView(int[] pixels, FaceMap map) {
    private static final int FACE_X = 8;
    private static final int HAT_X = 40;
    private static final int FACE_Y = 8;
    private static final int OPAQUE = 128;

    /**
     * What a viewer sees of the head front, in the order the game draws it: the face pixels, the marks made for the face layer over them, the hat layer over
     * that where it is solid, then the marks made for the hat layer. A mask is 64x64 in the skin's layout.
     *
     * @param face the 64 pixels of the head front, {@code hat} the 64 of the hat front (null for none)
     */
    public static int[] compose(int[] face, int[] hat, boolean hatVisible, List<int[]> faceMasks, List<int[]> hatMasks) {
        int[] out = new int[64];
        for (int i = 0; i < 64; i++) {
            out[i] = face != null && face.length == 64 ? face[i] | 0xFF000000 : 0xFF000000;
        }
        for (int[] mask : faceMasks) {
            over(out, mask, FACE_X);
        }
        if (hatVisible && hat != null && hat.length == 64) {
            for (int i = 0; i < 64; i++) {
                if (hat[i] >>> 24 >= OPAQUE) {
                    out[i] = hat[i] | 0xFF000000;
                }
            }
        }
        if (hatVisible) {
            for (int[] mask : hatMasks) {
                over(out, mask, HAT_X);
            }
        }
        return out;
    }

    private static void over(int[] out, int[] mask, int x0) {
        if (mask == null || mask.length != 64 * 64) {
            return;
        }
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int m = mask[(FACE_Y + y) * 64 + x0 + x];
                int a = m >>> 24;
                if (a == 0) {
                    continue;
                }
                int below = out[y * 8 + x];
                int r = ((m >> 16 & 0xFF) * a + (below >> 16 & 0xFF) * (255 - a)) / 255;
                int g = ((m >> 8 & 0xFF) * a + (below >> 8 & 0xFF) * (255 - a)) / 255;
                int b = ((m & 0xFF) * a + (below & 0xFF) * (255 - a)) / 255;
                out[y * 8 + x] = 0xFF000000 | r << 16 | g << 8 | b;
            }
        }
    }
}

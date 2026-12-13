package net.ofatech.supernaturalbloodlines.core.raceform;

/** A painting as a grey ramp: each pixel's luminance, the brightest opaque one made white, alpha kept. A Custom colour multiplied over it keeps the light and shade. Pure. */
public final class GreyRamp {
    private GreyRamp() {
    }

    public static int luma(int argb) {
        return ((argb >> 16 & 0xFF) * 299 + (argb >> 8 & 0xFF) * 587 + (argb & 0xFF) * 114) / 1000;
    }

    public static int[] of(int[] argb) {
        int max = 1;
        for (int p : argb) {
            if (p >>> 24 != 0) {
                max = Math.max(max, luma(p));
            }
        }
        int[] out = new int[argb.length];
        for (int i = 0; i < argb.length; i++) {
            int p = argb[i];
            if (p >>> 24 == 0) {
                continue;
            }
            int g = Math.min(255, luma(p) * 255 / max);
            out[i] = p & 0xFF000000 | g << 16 | g << 8 | g;
        }
        return out;
    }
}

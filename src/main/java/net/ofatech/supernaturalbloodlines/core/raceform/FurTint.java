package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * Recolours a fur pattern: every pixel becomes the chosen colour scaled by how bright that pixel is against the pattern's average, so the dark and light detail of the
 * pattern stays and the pattern as a whole takes the colour. Alpha is kept, a clear pixel stays clear. Pure: ARGB ints in, ARGB ints out.
 */
public final class FurTint {
    private FurTint() {
    }

    static int luma(int argb) {
        return 299 * (argb >> 16 & 0xFF) + 587 * (argb >> 8 & 0xFF) + 114 * (argb & 0xFF);
    }

    public static int[] tint(int[] pattern, int rgb) {
        long sum = 0;
        int n = 0;
        for (int argb : pattern) {
            if (argb >>> 24 != 0) {
                sum += luma(argb);
                n++;
            }
        }
        int[] out = new int[pattern.length];
        if (n == 0) {
            return out;
        }
        double mean = Math.max(1.0, (double) sum / n);
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        for (int i = 0; i < pattern.length; i++) {
            int argb = pattern[i];
            if (argb >>> 24 == 0) {
                continue;
            }
            double k = luma(argb) / mean;
            out[i] = argb & 0xFF000000 | channel(r, k) << 16 | channel(g, k) << 8 | channel(b, k);
        }
        return out;
    }

    private static int channel(int c, double k) {
        return (int) Math.max(0, Math.min(255, Math.round(c * k)));
    }
}

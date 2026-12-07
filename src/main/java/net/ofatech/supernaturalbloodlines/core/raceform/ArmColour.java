package net.ofatech.supernaturalbloodlines.core.raceform;

/** The colour of a creature that has no arm part to draw in the first person: the average of the opaque pixels of its texture, as 0xrrggbb. */
public final class ArmColour {
    public static final int FALLBACK = 0x808080;

    private ArmColour() {
    }

    /** @param argb pixels as 0xaarrggbb */
    public static int average(int[] argb) {
        long r = 0;
        long g = 0;
        long b = 0;
        long n = 0;
        for (int p : argb) {
            if ((p >>> 24) < 128) {
                continue;
            }
            r += (p >> 16) & 0xFF;
            g += (p >> 8) & 0xFF;
            b += p & 0xFF;
            n++;
        }
        return n == 0 ? FALLBACK : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }
}

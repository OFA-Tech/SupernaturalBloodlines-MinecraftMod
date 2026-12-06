package net.ofatech.supernaturalbloodlines.core.raceform;

/** The grey of a desiccated body: a skin pixel drawn toward its own luminance, then multiplied by the look's tint to darken it. */
public final class Grey {
    private Grey() {
    }

    /**
     * @param argb one pixel of the skin, 0xaarrggbb
     * @param amount 0 keeps the colour, 1 is fully grey (clamped)
     * @param tint 0xrrggbb multiplied after the grey, or {@link Tint#NONE}
     */
    public static int pixel(int argb, float amount, int tint) {
        float k = Math.max(0f, Math.min(1f, amount));
        int r = argb >> 16 & 0xff;
        int g = argb >> 8 & 0xff;
        int b = argb & 0xff;
        float lum = 0.299f * r + 0.587f * g + 0.114f * b;
        int out = argb & 0xff000000 | Math.round(r + (lum - r) * k) << 16 | Math.round(g + (lum - g) * k) << 8 | Math.round(b + (lum - b) * k);
        return tint == Tint.NONE ? out : Tint.multiply(out, tint);
    }
}

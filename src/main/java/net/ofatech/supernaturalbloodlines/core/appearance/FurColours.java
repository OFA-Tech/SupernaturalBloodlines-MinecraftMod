package net.ofatech.supernaturalbloodlines.core.appearance;

/**
 * What a werewolf's fur colour starts from and how the picker's hue, saturation and brightness make one. Werewolves' eleven skins per wolf form are patterns of one
 * fur in different colours; a player who had one of them keeps that look: their old skin number maps to the average colour of that texture (the closest single
 * colour to it), and until they pick a colour Werewolves' own skin is drawn as it always was. Pure.
 */
public final class FurColours {
    /** The average RGB of each of Werewolves' 11 beast skins (werewolf/beast/beast_N.png) and survivalist skins, measured over their opaque pixels. */
    private static final int[] BEAST = {0x180C06, 0x23120A, 0x131417, 0x270303, 0x34322F, 0x180601, 0x120905, 0x0A0A0C, 0xD2D3D2, 0x9B979F, 0x9C6F5A};
    private static final int[] SURVIVALIST = {0x180C06, 0x23120A, 0x131417, 0x280303, 0x34322F, 0x180601, 0x120905, 0x0A0A0C, 0xD1D1D0, 0x9B979F, 0x9C705B};

    /** The average RGB of the three ears-and-claws textures of the human form (werewolf/human/werewolf_ear_claws_N.png): brown, black, dark red. */
    private static final int[] EARS = {0x190E09, 0x0C0E0E, 0x1C0304};

    private FurColours() {
    }

    private static int[] table(String form) {
        return "SURVIVALIST".equals(form) ? SURVIVALIST : "HUMAN".equals(form) ? EARS : BEAST;
    }

    /** How many of Werewolves' own presets this form has, as measured (the real count comes from Werewolves; this is what the tables hold). */
    public static int presets(String form) {
        return table(form).length;
    }

    /** The colour closest to the skin the player had: that texture's average colour; a number out of range is the nearest skin. */
    public static int closestColour(String form, int skinIndex) {
        int[] table = table(form);
        return table[Math.max(0, Math.min(table.length - 1, skinIndex))];
    }

    /**
     * Where Custom starts for a player on this preset. The human form starts from the colour its swatch shows: the three ears averages are all under 12% brightness,
     * so starting there drew the same black ears and the click looked like it did nothing. A wolf's fur keeps the exact average (its pattern carries the look).
     */
    public static int customStart(String form, int skinIndex) {
        int average = closestColour(form, skinIndex);
        return "HUMAN".equals(form) ? swatch(average) : average;
    }

    /**
     * The colour a preset's swatch is drawn in: the preset's own average colour, lifted to a brightness a swatch can show (most of Werewolves' skins are near black, so
     * their true averages would be eight black squares); hue and saturation are kept.
     */
    public static int swatch(int rgb) {
        float[] hsb = toHsb(rgb);
        return fromHsb(hsb[0], hsb[1], Math.max(hsb[2], 0.34f));
    }

    /** Hue (0 to 1), saturation (0 to 1) and brightness (0 to 1) of an RGB colour. */
    public static float[] toHsb(int rgb) {
        float r = (rgb >> 16 & 0xFF) / 255f;
        float g = (rgb >> 8 & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float h;
        if (d == 0) {
            h = 0;
        } else if (max == r) {
            h = ((g - b) / d % 6 + 6) % 6 / 6f;
        } else if (max == g) {
            h = ((b - r) / d + 2) / 6f;
        } else {
            h = ((r - g) / d + 4) / 6f;
        }
        return new float[] {h, max == 0 ? 0 : d / max, max};
    }

    /** The RGB of a hue, saturation and brightness (each clamped to 0 to 1; a hue of 1 is the red of 0). */
    public static int fromHsb(float h, float s, float v) {
        h = (h - (float) Math.floor(h));
        s = Math.max(0, Math.min(1, s));
        v = Math.max(0, Math.min(1, v));
        float c = v * s;
        float x = c * (1 - Math.abs(h * 6 % 2 - 1));
        float m = v - c;
        float r;
        float g;
        float b;
        switch ((int) (h * 6)) {
            case 0 -> {
                r = c;
                g = x;
                b = 0;
            }
            case 1 -> {
                r = x;
                g = c;
                b = 0;
            }
            case 2 -> {
                r = 0;
                g = c;
                b = x;
            }
            case 3 -> {
                r = 0;
                g = x;
                b = c;
            }
            case 4 -> {
                r = x;
                g = 0;
                b = c;
            }
            default -> {
                r = c;
                g = 0;
                b = x;
            }
        }
        return Math.round((r + m) * 255) << 16 | Math.round((g + m) * 255) << 8 | Math.round((b + m) * 255);
    }
}

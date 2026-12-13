package net.ofatech.supernaturalbloodlines.core.raceform;

/** A colour a body or a piece is multiplied by, written {@code #rrggbb} in looks.json. */
public final class Tint {
    /** No tint of its own: the piece's or the body's default stands. */
    public static final int NONE = -1;

    /** A player's Custom colour (owner 2026-12-13): {@code CUSTOM | rgb}, drawn on the piece's grey ramp rather than over its own colours. */
    public static final int CUSTOM = 0x1000000;

    private Tint() {
    }

    public static boolean custom(int tint) {
        return tint != NONE && (tint & CUSTOM) != 0;
    }

    /** The colour of a tint without its Custom mark. */
    public static int rgb(int tint) {
        return tint == NONE ? NONE : tint & 0xFFFFFF;
    }

    /** @return the colour as 0xrrggbb, or {@link #NONE} for text that is not {@code #rrggbb} */
    public static int parse(String text) {
        if (text == null || !text.matches("#[0-9a-fA-F]{6}")) {
            return NONE;
        }
        return Integer.parseInt(text.substring(1), 16);
    }

    /** One channel of an 0xaarrggbb colour times the same channel of an 0xrrggbb tint. */
    public static int multiply(int argb, int rgb) {
        int a = argb >>> 24;
        int r = (argb >> 16 & 0xff) * (rgb >> 16 & 0xff) / 255;
        int g = (argb >> 8 & 0xff) * (rgb >> 8 & 0xff) / 255;
        int b = (argb & 0xff) * (rgb & 0xff) / 255;
        return a << 24 | r << 16 | g << 8 | b;
    }
}

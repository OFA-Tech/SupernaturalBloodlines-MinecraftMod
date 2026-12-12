package net.ofatech.supernaturalbloodlines.core.appearance;

import net.ofatech.supernaturalbloodlines.core.bloodline.WolfState;

/**
 * The glowing eye colour of a werewolf, Teen Wolf style, decided by rank and never chosen: Omega and Beta gold, an Alpha red, a wolf that killed an innocent electric
 * blue (it overrides gold, an Alpha stays red), a True Alpha red with a gold ring. A pack rank that is none (a wolf with no pack) reads as gold. The colour has a
 * {@code core} (the lit centre) and a {@code rim} (the darker pixels round it, the ring of a True Alpha). Pure.
 */
public final class WolfEyeColour {
    public static final int GOLD = 0xFFC21A;
    public static final int RED = 0xFF1E1E;
    public static final int BLUE = 0x1EA8FF;

    /** How much darker the rim of an ordinary colour is than its core, in percent. */
    private static final int RIM_PERCENT = 80;

    /** RGB (no alpha) of the lit centre and of the rim. */
    public record Colour(int core, int rim) {
    }

    private WolfEyeColour() {
    }

    public static Colour of(WolfState wolf) {
        return of(wolf.rank(), wolf.killedInnocent());
    }

    public static Colour of(WolfState.Rank rank, boolean killedInnocent) {
        return switch (rank) {
            case TRUE_ALPHA -> new Colour(RED, GOLD);
            case ALPHA -> plain(RED);
            default -> plain(killedInnocent ? BLUE : GOLD);
        };
    }

    private static Colour plain(int rgb) {
        return new Colour(rgb, scale(rgb, RIM_PERCENT));
    }

    /** The colour with every channel scaled by {@code percent}: the same hue, darker below 100. */
    public static int scale(int rgb, int percent) {
        int r = Math.min(255, (rgb >> 16 & 0xFF) * percent / 100);
        int g = Math.min(255, (rgb >> 8 & 0xFF) * percent / 100);
        int b = Math.min(255, (rgb & 0xFF) * percent / 100);
        return r << 16 | g << 8 | b;
    }
}

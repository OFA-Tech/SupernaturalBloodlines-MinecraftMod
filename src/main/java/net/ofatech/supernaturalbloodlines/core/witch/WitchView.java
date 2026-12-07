package net.ofatech.supernaturalbloodlines.core.witch;

/** Client side: the size of the player's mana pool as the server last said it (0 until it did, so no bar is drawn). */
public final class WitchView {
    private static volatile double max;

    private WitchView() {
    }

    public static double max() {
        return max;
    }

    public static void set(double value) {
        max = value;
    }
}

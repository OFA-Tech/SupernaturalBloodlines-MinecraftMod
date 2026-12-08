package net.ofatech.supernaturalbloodlines.core.blood;

/** What an Original pays to bottle their own blood (R830): more than half of a full bar. Pure. */
public final class BottleCost {
    private BottleCost() {
    }

    /** ceil(max / 2) + 1 blood points of a bar that holds {@code max}. */
    public static int of(int max) {
        return (max + 1) / 2 + 1;
    }

    public static boolean enough(int have, int max) {
        return have >= of(max);
    }
}

package net.ofatech.supernaturalbloodlines.core.witch;

/** R783: a spell's mastery tier from its cast count, and what a tier does. 0 Beginner, 1 Intermediate, 2 Advanced, 3 Saint. No game classes. */
public final class WitchTier {
    public static final int MAX = 3;
    private static final int[] CASTS = {0, 20, 60, 150};
    public static final String[] NAMES = {"Beginner", "Intermediate", "Advanced", "Saint"};

    private WitchTier() {
    }

    public static int of(int casts) {
        int tier = 0;
        for (int t = 1; t <= MAX; t++) {
            if (casts >= CASTS[t]) {
                tier = t;
            }
        }
        return tier;
    }

    /** The casts a spell needs for {@code tier}. */
    public static int castsFor(int tier) {
        return CASTS[clamp(tier)];
    }

    private static int clamp(int tier) {
        return Math.max(0, Math.min(MAX, tier));
    }

    public static double power(int tier) {
        return 1.0 + 0.25 * clamp(tier);
    }

    public static double area(int tier) {
        return 1.0 + 0.15 * clamp(tier);
    }

    public static double costFactor(int tier) {
        return 1.0 + 0.15 * clamp(tier);
    }

    /** Saint casts without an incantation and recovers faster. */
    public static boolean silent(int tier) {
        return tier >= MAX;
    }

    public static int bonusMana(int tier) {
        return 25 * clamp(tier);
    }

    public static int cooldownTicks(int seconds, int tier) {
        int ticks = seconds * 20;
        return silent(tier) ? ticks * 3 / 4 : ticks;
    }
}

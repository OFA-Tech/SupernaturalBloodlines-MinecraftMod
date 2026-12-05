package net.ofatech.supernaturalbloodlines.core.raceform;

/** What a family rite costs in EP: the base, times 1, 2 or 4 by tier, times 2 for a slow route. */
public final class FormCost {
    private FormCost() {
    }

    public static int tierFactor(int tier) {
        return switch (tier) {
            case 2 -> 2;
            case 3 -> 4;
            default -> 1;
        };
    }

    public static long ep(long base, int tier, boolean slow) {
        return base * tierFactor(tier) * (slow ? 2 : 1);
    }
}

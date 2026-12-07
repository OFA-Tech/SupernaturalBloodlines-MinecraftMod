package net.ofatech.supernaturalbloodlines.core.witch;

/** R784: how much a witch type's real Tensura magic is boosted at a mastery tier (0 to 3), as changes to the attribute's base of 1.0. No game classes. */
public final class WitchBoost {
    private WitchBoost() {
    }

    private static int t(int tier) {
        return Math.max(0, Math.min(WitchTier.MAX, tier));
    }

    /** Magic cost multiplier: a cut of 10 % at Beginner, 25 % at Saint. */
    public static double costChange(int tier) {
        return -(0.10 + 0.05 * t(tier));
    }

    /** Chant speed. */
    public static double chantChange(int tier) {
        return 0.10 + 0.10 * t(tier);
    }

    /** Magicule regeneration multiplier. */
    public static double regenChange(int tier) {
        return 0.10 + 0.10 * t(tier);
    }

    /** The flame, water, wind, earth and lightning boosts. */
    public static double elementChange(int tier) {
        return 0.05 + 0.05 * t(tier);
    }
}

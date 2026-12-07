package net.ofatech.supernaturalbloodlines.core.witch;

/** R781: the witch mana pool. No game classes. */
public final class WitchMana {
    private WitchMana() {
    }

    public static double max(double base, int tier) {
        return base + WitchTier.bonusMana(tier);
    }

    /** The pool after {@code seconds} of regeneration: never below 0, never above {@code max}. */
    public static double regen(double mana, double max, double perSecond, int seconds) {
        return Math.max(0.0, Math.min(max, mana + perSecond * seconds));
    }

    public static boolean has(double mana, double cost) {
        return mana >= cost;
    }

    public static double take(double mana, double cost) {
        return Math.max(0.0, mana - cost);
    }
}

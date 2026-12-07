package net.ofatech.supernaturalbloodlines.core.witch;

/** R782: which pool pays for a cast (exactly one) and how much. No game classes. */
public final class WitchCost {
    public enum Source { SIPHON, MAGICULE, MANA }

    private WitchCost() {
    }

    /** A siphoner or heretic pays by siphoning; otherwise Tensura's magicule when the player has Tensura storage; otherwise the witch mana. */
    public static Source source(boolean siphonKind, boolean tensura, boolean haveStorage) {
        if (siphonKind) {
            return Source.SIPHON;
        }
        return tensura && haveStorage ? Source.MAGICULE : Source.MANA;
    }

    /** @param tensuraMultiplier Tensura's {@code MAGIC_COST_MULTIPLIER} value (1.0 without); only the magicule price uses it */
    public static double amount(Source source, double manaCost, int tier, double siphonPerMana, double magiculePerMana, double tensuraMultiplier) {
        double mana = manaCost * WitchTier.costFactor(tier);
        return switch (source) {
            case MANA -> mana;
            case SIPHON -> mana * siphonPerMana;
            case MAGICULE -> mana * magiculePerMana * tensuraMultiplier;
        };
    }
}

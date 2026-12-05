package net.ofatech.supernaturalbloodlines.core.raceform;

/** The human form's race bonuses: the positive part is scaled down, a drawback is left alone. */
public final class HumanBonus {
    private HumanBonus() {
    }

    public static double scale(double modifier, boolean human, double penalty) {
        if (!human || modifier <= 0) {
            return modifier;
        }
        return modifier * (1 - Math.min(1, Math.max(0, penalty)));
    }
}

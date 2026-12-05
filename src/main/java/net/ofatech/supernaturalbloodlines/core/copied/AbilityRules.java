package net.ofatech.supernaturalbloodlines.core.copied;

/** The one decision about using an ability, and the two scalings. Pure: the part reads the facts and acts on the answer. */
public final class AbilityRules {
    public enum Use { OK, OFF, NO_FORM, COOLDOWN, RATE, NO_MAGICULE }

    /** @param held the form is held and its entry lists the kind; @param ready the kind's cooldown is over; @param rateOk no ability was used in the last few ticks */
    public record Facts(boolean on, boolean held, boolean ready, boolean rateOk, double magicule, double cost) {
    }

    private AbilityRules() {
    }

    public static Use canUse(Facts f) {
        if (!f.on()) {
            return Use.OFF;
        }
        if (!f.held()) {
            return Use.NO_FORM;
        }
        if (!f.ready()) {
            return Use.COOLDOWN;
        }
        if (!f.rateOk()) {
            return Use.RATE;
        }
        return f.magicule() < f.cost() ? Use.NO_MAGICULE : Use.OK;
    }

    public static double cost(int base, double factor) {
        return Math.max(0.0, base * factor);
    }

    public static int cooldown(int base, double factor) {
        return Math.max(1, (int) Math.round(base * factor));
    }
}

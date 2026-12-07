package net.ofatech.supernaturalbloodlines.core.blood;

/**
 * One value for a hybrid type's hunger and blood (R546): the thirst (0 to 20) is the truth and vanilla's food level is a mirror of it, as Vampirism pins a
 * vampire's food and moves its exhaustion into blood. Every tick the mirror is read: vanilla can only lower it (exhaustion, starvation, the Hunger effect), so a
 * lower food level is blood spent, and a higher one is eaten food, which gives no blood. Pure.
 */
public final class HybridHunger {
    /** No mirror written yet (a login, a world load): the saved blood is kept and the food level is set from it. */
    public static final int UNKNOWN = -1;

    private HybridHunger() {
    }

    /**
     * The blood after this tick.
     *
     * @param mirrored the food level we wrote last, or {@link #UNKNOWN}
     * @param thirst the blood now (a change not made through the mirror is an outside source and wins)
     * @param food the vanilla food level now
     */
    public static int blood(int mirrored, int thirst, int food) {
        if (mirrored != thirst) {
            return thirst;
        }
        return Math.max(0, Math.min(thirst, food));
    }
}

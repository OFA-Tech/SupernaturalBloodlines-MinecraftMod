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

    /** Saturation per drop of human-like blood, and of animal blood (raw meat, animals, crafted blood): human blood lasts longer, as in the show (owner 2026-12-09). */
    public static final float HUMAN_SATURATION = 1.2f;
    public static final float ANIMAL_SATURATION = 0.3f;

    /**
     * The blood saturation after this tick, kept in vanilla's saturation so exhaustion spends it before blood, as Vampirism does. Vanilla can only lower it (exhaustion);
     * eaten food that raised it is taken back. Never above the blood, as vanilla caps saturation at the food level.
     *
     * @param mirrored the saturation we wrote last, or {@link #UNKNOWN} (a login keeps the saved value)
     */
    public static float saturation(float mirrored, float now, int blood) {
        float kept = mirrored < 0 ? now : Math.min(mirrored, now);
        return Math.max(0f, Math.min(kept, blood));
    }

    /** The saturation after drinking {@code drops} of blood, human-like or not, with the blood at {@code bloodAfter}. */
    public static float fed(float saturation, int drops, boolean human, int bloodAfter) {
        return Math.min(bloodAfter, saturation + drops * (human ? HUMAN_SATURATION : ANIMAL_SATURATION));
    }
}

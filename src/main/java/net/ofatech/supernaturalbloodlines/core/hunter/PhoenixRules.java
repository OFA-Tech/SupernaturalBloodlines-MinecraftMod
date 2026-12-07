package net.ofatech.supernaturalbloodlines.core.hunter;

/** The Phoenix Sword, Eight Lives and the Hunter's Curse (R820 to R826): the numbers and the pure rules. */
public final class PhoenixRules {
    public static final int HIDE_TICKS = 12000;
    public static final int HAUNT_TICKS = 12000;
    public static final int TRAP_WINDOW_TICKS = 12000;
    public static final int CURSE_TICKS = 24000;
    public static final int HAUNT_HALLUCINATION_TICKS = 600;
    public static final int CURSE_INTERVAL = 400;
    public static final int CURSE_JITTER = 100;
    public static final double SENSE_RANGE = 48.0;
    public static final double SWORD_SENSE_RANGE = 128.0;
    public static final int EIGHT_LIVES_MIN_LEVEL = 5;
    public static final double FINAL_DAMAGE_SHARE = 0.7;
    /** The days of game time a queued final-death blow waits for a target that is not here. */
    public static final long PENDING_TICKS = 3 * 24000L;

    private PhoenixRules() {
    }

    /** A soul is trapped only in a vampire-blooded creature that is not an Original (the white oak rule stays). */
    public static boolean trappable(boolean vampiric, boolean original) {
        return vampiric && !original;
    }

    public static boolean lethal(float healthAfter) {
        return healthAfter <= 0;
    }

    /** The heavy blow of a holder's final death: 70% of the maximum, never more than leaves one health point. */
    public static float finalDamage(float health, float max) {
        return Math.max(0f, Math.min((float) (max * FINAL_DAMAGE_SHARE), health - 1f));
    }

    public static boolean hidden(long hiddenUntil, long now) {
        return now < hiddenUntil;
    }

    public static boolean active(long until, long now) {
        return now < until;
    }

    public static int ticksLeft(long until, long now) {
        return (int) Math.max(0, until - now);
    }
}

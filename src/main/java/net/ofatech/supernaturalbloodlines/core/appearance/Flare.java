package net.ofatech.supernaturalbloodlines.core.appearance;

/**
 * The supernatural flare (owner 2026-12-13, "vamping out"): any supernatural action, a feed or a bite, a fight, or hunger lights the eyes of a vampire, a werewolf or a
 * hybrid kind ({@code EyeLight#now}). An action, a feed or a hit holds it for {@link #HOLD_TICKS}; hunger holds it while the blood bar is at {@link #HUNGRY_AT} or less.
 * Pure.
 */
public final class Flare {
    /** Five seconds after the last action, sip or hit, dealt or taken. */
    public static final int HOLD_TICKS = 100;
    /**
     * Hungry: 6 of 20 or less (three drops), on Vampirism's blood bar for a vampire and on the hybrid blood bar (their food bar) for a hybrid kind. It is the line under
     * which a player can no longer sprint.
     */
    public static final int HUNGRY_AT = 6;
    /** No trigger yet. */
    public static final long NEVER = Long.MIN_VALUE;

    private Flare() {
    }

    /** {@code blood}: the blood bar of a vampire or a hybrid kind, -1 for a player who has none. */
    public static boolean on(long now, long lastTrigger, int blood) {
        return lastTrigger != NEVER && now - lastTrigger <= HOLD_TICKS || blood >= 0 && blood <= HUNGRY_AT;
    }
}

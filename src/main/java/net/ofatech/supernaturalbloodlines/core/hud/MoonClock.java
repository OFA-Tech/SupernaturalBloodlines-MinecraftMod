package net.ofatech.supernaturalbloodlines.core.hud;

import net.ofatech.supernaturalbloodlines.core.moon.MoonRule;

/**
 * When the full moon forces a werewolf's shift, from the world clock alone, by the same window the rites and the lunar eclipse use ({@link MoonRule}: the
 * phase-0 day, after 12786 and before 23216, and never in a dimension with a fixed time). The client cannot know whether the player has moon control (a Moon
 * Ring, Moon Calm, free_will, an exempt rank, or {@code moon_bound_werewolves} turned off on the server), so the warning is shown to every werewolf. Pure.
 */
public final class MoonClock {
    private MoonClock() {
    }

    /**
     * @param phase the world's moon phase today (0 is full)
     * @return the ticks until the night of a full moon begins, 0 while it is that night, or -1 when today is not a full moon, the dimension has a fixed
     *         time, or the night has passed
     */
    public static long ticksUntilForcedShift(boolean hasFixedTime, int phase, long dayTime) {
        if (!MoonRule.isFullMoon(hasFixedTime, phase)) {
            return -1;
        }
        long timeOfDay = Math.floorMod(dayTime, 24_000L);
        if (timeOfDay <= MoonRule.NIGHT_START) {
            return MoonRule.NIGHT_START + 1 - timeOfDay;
        }
        return timeOfDay < MoonRule.NIGHT_END ? 0 : -1;
    }

    /** What the full moon does to this player tonight, as the server sees it. NONE: not a werewolf. */
    public enum State { NONE, WILL_SHIFT, CONTROLLED, SPARED_TONIGHT, NO_FORM }

    /** The HUD shows the moon from five minutes before the forced shift. */
    public static final long WARNING_TICKS = 6_000;

    /**
     * @param noForm     a werewolf with no Werewolves form unlocked: Werewolves has nothing to force
     * @param blocked    every form is cancelled tonight (the lunar eclipse, Shocked, a bound hybrid)
     * @param controlled moon control, the pack's gift included
     * @param spared     tonight's coin (born or anchor), Moon Calm or a Super Blue Moon
     */
    public static State state(boolean werewolf, boolean noForm, boolean blocked, boolean controlled, boolean spared) {
        if (!werewolf) {
            return State.NONE;
        }
        if (noForm) {
            return State.NO_FORM;
        }
        if (blocked) {
            return State.SPARED_TONIGHT;
        }
        return controlled ? State.CONTROLLED : spared ? State.SPARED_TONIGHT : State.WILL_SHIFT;
    }

    /** Day-time ticks as game ticks at the server's day clock speed (NeoForge's {@code getDayTimePerTick}, below 0 when nothing set one), rounded up. */
    public static long realTicks(long dayTicks, float dayTimePerTick) {
        if (dayTicks <= 0 || dayTimePerTick <= 0 || dayTimePerTick == 1f) {
            // shortcut: a frozen clock (0) is counted as running, the server's resend every second snaps it back; send a paused flag if that shows
            return dayTicks;
        }
        return (long) Math.ceil(dayTicks / (double) dayTimePerTick);
    }

    /** Whether the HUD shows the moon: the countdown before the night; the other states from the same time until the night ends. */
    public static boolean shown(State state, long ticks) {
        return switch (state) {
            case NONE -> false;
            case WILL_SHIFT -> ticks > 0 && ticks <= WARNING_TICKS;
            default -> ticks >= 0 && ticks <= WARNING_TICKS;
        };
    }

    /** {@code "1:40"} for 2000 ticks. */
    public static String clock(long ticks) {
        long s = Math.max(0, ticks) / 20;
        return (s / 60) + ":" + String.format("%02d", s % 60);
    }
}

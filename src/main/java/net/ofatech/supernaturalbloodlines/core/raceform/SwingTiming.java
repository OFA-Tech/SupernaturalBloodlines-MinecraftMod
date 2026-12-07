package net.ofatech.supernaturalbloodlines.core.raceform;

/**
 * The numbers of a creature copy's attack: how long the player's swing is, how fast the creature's clip must play to fit it, and how many ticks pass between a
 * click and the arm being up. A creature's attack clip is made for the creature (Tensura's lizardman: a 3 tick blend then 7.5 ticks), longer than the 6 ticks
 * of a player's swing, so unscaled the arm is late on a click and still moving when the next one comes.
 */
public final class SwingTiming {
    /** Faster than this looks like a twitch, whatever the clip's length. */
    public static final double MAX_SPEED = 3.0;
    private static final int BASE_SWING = 6;

    private SwingTiming() {
    }

    /** Vanilla's swing length: 6 ticks, shorter by 1 + amplifier with Haste, longer by 2 * (1 + amplifier) with Mining Fatigue; -1 means no such effect. */
    public static int swingTicks(int hasteAmplifier, int fatigueAmplifier) {
        int ticks = BASE_SWING;
        if (hasteAmplifier >= 0) {
            ticks -= 1 + hasteAmplifier;
        } else if (fatigueAmplifier >= 0) {
            ticks += (1 + fatigueAmplifier) * 2;
        }
        return Math.max(1, ticks);
    }

    /** The playback speed that makes blend plus clip last one swing; never slower than normal, never over {@link #MAX_SPEED}. A time that is no number plays normally. */
    public static double speed(double clipTicks, double blendTicks, double swingTicks) {
        if (!(clipTicks > 0) || !(blendTicks >= 0) || !(swingTicks > 0)) {
            return 1.0;
        }
        double wanted = (clipTicks + blendTicks) / swingTicks;
        return Math.min(MAX_SPEED, Math.max(1.0, wanted));
    }

    public static double totalTicks(double clipTicks, double blendTicks, double speed) {
        return (clipTicks + blendTicks) / speed;
    }

    public static double blendTicks(double blendTicks, double speed) {
        return blendTicks / speed;
    }

    /** Ticks from the click to the clip's key pose (the arm up), counting the blend into it. */
    public static double ticksToPeak(double peakInClipTicks, double blendTicks, double speed) {
        return (peakInClipTicks + blendTicks) / speed;
    }
}

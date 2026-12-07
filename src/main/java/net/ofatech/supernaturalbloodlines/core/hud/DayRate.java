package net.ofatech.supernaturalbloodlines.core.hud;

/**
 * How many day-time ticks pass in one game tick (R703). Vanilla is 1; Better Days and Serene Seasons Plus slow or speed the clock by season and by day or night,
 * so "2000 ticks to the full moon" on the day clock is not 2000 ticks of waiting. Watched one tick at a time on the client, smoothed, and a time set (a jump)
 * is not a speed. Pure.
 */
public final class DayRate {
    private static final double SMOOTHING = 0.03;
    private static final double MIN = 0.05;
    private static final double MAX = 20;
    private static final long JUMP = 50;

    private double rate = 1;
    private long lastDay = Long.MIN_VALUE;
    private long lastGame = Long.MIN_VALUE;

    /** One look at the clocks; call it once per client tick (a gap of a few ticks is fine). */
    public void observe(long dayTime, long gameTime) {
        if (lastGame == Long.MIN_VALUE || gameTime < lastGame) {
            rate = 1;
        } else if (gameTime > lastGame) {
            long game = gameTime - lastGame;
            long day = dayTime - lastDay;
            if (day >= 0 && day <= game * JUMP) {
                rate += ((double) day / game - rate) * SMOOTHING;
            }
        }
        lastDay = dayTime;
        lastGame = gameTime;
    }

    /** The game ticks that {@code dayTicks} of the day clock take at the speed seen now. */
    public long realTicks(long dayTicks) {
        return (long) Math.ceil(dayTicks / Math.max(MIN, Math.min(MAX, rate)));
    }
}

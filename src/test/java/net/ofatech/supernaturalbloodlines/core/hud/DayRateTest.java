package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** R703: Better Days and Serene Seasons Plus change how fast the day time runs, so a count of day-time ticks is not a count of game ticks. */
class DayRateTest {
    /** Runs {@code ticks} game ticks in which the day time advances {@code perTick} each. */
    private static DayRate run(DayRate rate, long ticks, double perTick, long startDay, long startGame) {
        double day = startDay;
        for (long t = 0; t < ticks; t++) {
            day += perTick;
            rate.observe((long) day, startGame + t + 1);
        }
        return rate;
    }

    @Test
    void aVanillaDayIsOneToOne() {
        DayRate rate = run(new DayRate(), 200, 1.0, 1000, 0);
        assertEquals(2000, rate.realTicks(2000));
    }

    @Test
    void aSlowSummerDayTakesLongerInRealTime() {
        DayRate rate = run(new DayRate(), 400, 0.5, 1000, 0);
        long real = rate.realTicks(1000);
        assertTrue(real > 1900 && real < 2100, "1000 day ticks at half speed are about 2000 real ticks, not " + real);
    }

    @Test
    void aFastNightIsShorterInRealTime() {
        DayRate rate = run(new DayRate(), 400, 2.0, 1000, 0);
        long real = rate.realTicks(1000);
        assertTrue(real > 450 && real < 550, "1000 day ticks at double speed are about 500 real ticks, not " + real);
    }

    @Test
    void aTimeSetIsNotASpeed() {
        DayRate rate = run(new DayRate(), 200, 1.0, 1000, 0);
        rate.observe(18000, 201);
        assertEquals(2000, rate.realTicks(2000));
    }

    @Test
    void aNewWorldStartsAgain() {
        DayRate rate = run(new DayRate(), 400, 0.5, 1000, 5000);
        rate.observe(300, 10);
        assertEquals(1000, rate.realTicks(1000));
    }

    @Test
    void nothingSeenYetIsVanilla() {
        assertEquals(1234, new DayRate().realTicks(1234));
    }

    @Test
    void aFrozenClockStaysFiniteAndLong() {
        DayRate rate = run(new DayRate(), 600, 0.0, 1000, 0);
        long real = rate.realTicks(100);
        assertTrue(real >= 100 && real <= 100 * 20, "a frozen day clock gave " + real);
    }
}

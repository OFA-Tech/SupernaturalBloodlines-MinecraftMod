package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.ofatech.supernaturalbloodlines.core.hud.MoonClock.State;
import org.junit.jupiter.api.Test;

class MoonCountdownTest {
    @Test
    void itCountsDownTwentyTicksASecondOfGameTimeFromTheServersValue() {
        MoonCountdown c = new MoonCountdown();
        c.accept(4_000, State.WILL_SHIFT, 100);
        assertEquals(4_000, c.left(100));
        assertEquals(3_900, c.left(200));
        assertEquals(State.WILL_SHIFT, c.state(200));
    }

    @Test
    void aServerValueWithinTwoSecondsKeepsTheLocalCountSoItDoesNotJump() {
        MoonCountdown c = new MoonCountdown();
        c.accept(4_000, State.WILL_SHIFT, 100);
        c.accept(3_920, State.WILL_SHIFT, 200); // 1 s ahead of the local count: kept
        assertEquals(3_900, c.left(200));
        c.accept(3_900 - 40, State.WILL_SHIFT, 200); // exactly 2 s behind: still kept
        assertEquals(3_900, c.left(200));
    }

    @Test
    void aServerValueMoreThanTwoSecondsOffSnapsTheCount() {
        MoonCountdown c = new MoonCountdown();
        c.accept(4_000, State.WILL_SHIFT, 100);
        c.accept(3_900 + 41, State.WILL_SHIFT, 200);
        assertEquals(3_941, c.left(200));
        c.accept(3_000, State.WILL_SHIFT, 300);
        assertEquals(3_000, c.left(300));
        assertEquals(2_980, c.left(320));
    }

    @Test
    void aNewStateIsTakenAtOnceWithItsValue() {
        MoonCountdown c = new MoonCountdown();
        c.accept(4_000, State.WILL_SHIFT, 100);
        c.accept(3_910, State.CONTROLLED, 200);
        assertEquals(State.CONTROLLED, c.state(200));
        assertEquals(3_910, c.left(200));
    }

    @Test
    void itNeverCountsBelowZeroAndNoValueMeansNoCountdown() {
        MoonCountdown c = new MoonCountdown();
        assertEquals(-1, c.left(0));
        assertEquals(State.NONE, c.state(0));
        c.accept(20, State.WILL_SHIFT, 0);
        assertEquals(0, c.left(60));
        c.accept(-1, State.NO_FORM, 60);
        assertEquals(-1, c.left(60));
        assertEquals(State.NO_FORM, c.state(100_000), "a state with no countdown does not go stale: the server sends it only when it changes");
    }

    @Test
    void aCountdownTheServerStoppedSendingGoesStale() {
        MoonCountdown c = new MoonCountdown();
        c.accept(4_000, State.WILL_SHIFT, 0);
        assertEquals(State.WILL_SHIFT, c.state(MoonCountdown.STALE));
        assertEquals(State.NONE, c.state(MoonCountdown.STALE + 1));
    }

    @Test
    void aClockThatWentBackSnapsAndResetForgetsEverything() {
        MoonCountdown c = new MoonCountdown();
        c.accept(4_000, State.WILL_SHIFT, 1_000);
        c.accept(3_990, State.WILL_SHIFT, 10); // a new world's clock
        assertEquals(3_990, c.left(10));
        c.reset();
        assertEquals(-1, c.left(10));
        assertEquals(State.NONE, c.state(10));
    }
}

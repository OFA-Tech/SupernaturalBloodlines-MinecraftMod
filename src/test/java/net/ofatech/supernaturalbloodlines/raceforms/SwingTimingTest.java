package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.raceform.SwingGate;
import net.ofatech.supernaturalbloodlines.core.raceform.SwingTiming;
import org.junit.jupiter.api.Test;

/** When a creature copy starts its attack clip again and how fast it plays it; the controller and the clock need a client. */
class SwingTimingTest {
    @Test
    void aSwingWhileNothingPlaysStartsTheClipAtOnce() {
        SwingGate g = new SwingGate();
        assertFalse(g.step(false, false));
        assertTrue(g.step(true, false));
    }

    @Test
    void aSwingWhileTheClipPlaysDoesNotRestartItButStartsItAgainTheMomentItEnds() {
        SwingGate g = new SwingGate();
        assertTrue(g.step(true, false));
        assertFalse(g.step(true, true), "the button held: a new swing mid-clip is not a restart");
        assertFalse(g.step(false, true));
        assertTrue(g.step(false, false), "the clip ended: the swing that came during it plays now, with no gap");
        assertFalse(g.step(false, false), "and only once");
    }

    @Test
    void manySwingsInOneClipAreOnePendingPlay() {
        SwingGate g = new SwingGate();
        g.step(true, true);
        g.step(true, true);
        g.step(true, true);
        assertTrue(g.step(false, false));
        assertFalse(g.step(false, false));
    }

    @Test
    void aFreshSwingAfterTheClipEndedAndNothingPendingJustStarts() {
        SwingGate g = new SwingGate();
        assertTrue(g.step(true, false));
        assertFalse(g.step(false, false));
        assertTrue(g.step(true, false));
    }

    @Test
    void theLizardmansAttackFitsTheSwing() {
        // animation.lizardman.attack is 0.375 s = 7.5 ticks after a 3 tick blend into it: 10.5 ticks for a 6 tick swing
        double speed = SwingTiming.speed(7.5, 3, SwingTiming.swingTicks(-1, -1));
        assertEquals(1.75, speed, 1e-9);
        assertEquals(6.0, SwingTiming.totalTicks(7.5, 3, speed), 1e-9);
        assertEquals(3.0 / 1.75, SwingTiming.blendTicks(3, speed), 1e-9, "the blend into the clip is cut by the same factor");
    }

    @Test
    void aClipThatAlreadyFitsIsNotSlowedDown() {
        assertEquals(1.0, SwingTiming.speed(3, 1, 6), 1e-9);
        assertEquals(1.0, SwingTiming.speed(0, 0, 6), 1e-9);
    }

    @Test
    void aVeryLongClipIsOnlySpedUpSoFar() {
        assertEquals(SwingTiming.MAX_SPEED, SwingTiming.speed(60, 3, 6), 1e-9);
    }

    @Test
    void nonsenseInputPlaysAtNormalSpeed() {
        assertEquals(1.0, SwingTiming.speed(Double.NaN, 3, 6), 1e-9);
        assertEquals(1.0, SwingTiming.speed(7.5, 3, 0), 1e-9);
        assertEquals(1.0, SwingTiming.speed(-2, 3, 6), 1e-9);
    }

    @Test
    void theSwingTakesVanillasSixTicksHasteShortensAndFatigueLengthensIt() {
        assertEquals(6, SwingTiming.swingTicks(-1, -1));
        assertEquals(5, SwingTiming.swingTicks(0, -1), "Haste I");
        assertEquals(3, SwingTiming.swingTicks(2, -1), "Haste III");
        assertEquals(8, SwingTiming.swingTicks(-1, 0), "Mining Fatigue I");
        assertEquals(3, SwingTiming.swingTicks(2, 0), "Haste wins over fatigue");
        assertEquals(1, SwingTiming.swingTicks(9, -1), "never below one tick");
    }

    @Test
    void theDelayIsReadAsTheTicksFromTheSwingToTheHitPose() {
        // lizardman: 3 tick blend, then the arm is up at 0.125 s = 2.5 ticks; unscaled that is 5.5 ticks after the click, scaled 1.75 times 3.14
        assertEquals(5.5, SwingTiming.ticksToPeak(2.5, 3, 1.0), 1e-9);
        assertEquals(5.5 / 1.75, SwingTiming.ticksToPeak(2.5, 3, 1.75), 1e-9);
    }
}

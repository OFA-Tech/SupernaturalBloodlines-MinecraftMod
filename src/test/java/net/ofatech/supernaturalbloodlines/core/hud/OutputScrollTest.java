package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class OutputScrollTest {
    @Test
    void oneNotchIsOneStepEachWay() {
        OutputScroll s = new OutputScroll();
        assertEquals(1, s.take(1.0));
        assertEquals(-1, s.take(-1.0));
    }

    @Test
    void aFlingIsCappedAtThreeNotches() {
        OutputScroll s = new OutputScroll();
        assertEquals(OutputScroll.MAX_NOTCHES, s.take(12.0));
        assertEquals(-OutputScroll.MAX_NOTCHES, s.take(-40.0));
    }

    @Test
    void trackpadFractionsAddUpToANotch() {
        OutputScroll s = new OutputScroll();
        assertEquals(0, s.take(0.4));
        assertEquals(0, s.take(0.4));
        assertEquals(1, s.take(0.4));
        assertEquals(0, s.take(0.1)); // 0.2 + 0.1 carried
    }

    @Test
    void turningBackDropsTheCarry() {
        OutputScroll s = new OutputScroll();
        assertEquals(0, s.take(0.9));
        assertEquals(0, s.take(-0.5));
        assertEquals(-1, s.take(-0.5));
    }

    @Test
    void nothingForZeroOrNaN() {
        OutputScroll s = new OutputScroll();
        assertEquals(0, s.take(0));
        assertEquals(0, s.take(Double.NaN));
        assertEquals(0, s.take(Double.POSITIVE_INFINITY));
        assertEquals(1, s.take(1.0));
    }

    @Test
    void resetForgetsTheCarry() {
        OutputScroll s = new OutputScroll();
        s.take(0.9);
        s.reset();
        assertEquals(0, s.take(0.2));
    }

    @Test
    void theHeldSlotWinsOverTheLastUsed() {
        assertEquals(4, OutputScroll.target(4, 1));
        assertEquals(1, OutputScroll.target(-1, 1));
        assertEquals(-1, OutputScroll.target(-1, -1));
    }

    @Test
    void labels() {
        assertEquals("40%", OutputScroll.label("scale", 0.4));
        assertEquals("100%", OutputScroll.label("scale", 1.0));
        assertEquals("15", OutputScroll.label("scale", 15f)); // Fighter keeps an attack boost, not a share
        assertEquals("12", OutputScroll.label("range", 12));
        assertEquals("x1.5", OutputScroll.label("size", 1.5));
        assertEquals("3", OutputScroll.label("clones", 3));
        assertEquals(OutputScroll.UNKNOWN, OutputScroll.label(null, 0));
        assertEquals(OutputScroll.UNKNOWN, OutputScroll.label("range", Double.NaN));
    }
}

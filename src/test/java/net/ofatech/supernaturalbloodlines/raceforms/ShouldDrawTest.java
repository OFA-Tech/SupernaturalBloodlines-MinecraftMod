package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.core.raceform.ShouldDraw;
import org.junit.jupiter.api.Test;

/** When this mod draws a form: it steps aside for another mod's own drawing of the player. */
class ShouldDrawTest {
    @Test
    void taratectRendersItself() {
        assertFalse(ShouldDraw.decide(true, false, false, true, false));
    }

    @Test
    void werewolfFormWins() {
        assertFalse(ShouldDraw.decide(false, true, false, true, false));
    }

    @Test
    void disguiseWins() {
        assertFalse(ShouldDraw.decide(false, false, true, true, false));
    }

    @Test
    void plainTrueFormDraws() {
        assertTrue(ShouldDraw.decide(false, false, false, true, false));
    }

    @Test
    void humanFormDrawsOnlyItsPieces() {
        assertTrue(ShouldDraw.decide(false, false, false, false, true));
        assertFalse(ShouldDraw.decide(false, true, false, false, true));
    }

    @Test
    void noFormDrawsNothing() {
        assertFalse(ShouldDraw.decide(false, false, false, false, false));
    }
}

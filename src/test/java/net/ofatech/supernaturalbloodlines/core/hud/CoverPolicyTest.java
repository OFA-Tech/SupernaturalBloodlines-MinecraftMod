package net.ofatech.supernaturalbloodlines.core.hud;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CoverPolicyTest {
    /** The policy has no world and no server input: the title screen and a server without our channel are covered like every other place. */
    @Test
    void coversOnTheTitleScreenAndOnAServerWithoutOurChannel() {
        assertTrue(CoverPolicy.cover(true, true));
    }

    @Test
    void turningOffTheHudStopsCoveringEvenWithHideCoveredKeysOn() {
        assertFalse(CoverPolicy.cover(false, true));
    }

    @Test
    void theOptionOffGivesTheKeysBack() {
        assertFalse(CoverPolicy.cover(true, false));
        assertFalse(CoverPolicy.cover(false, false));
    }
}

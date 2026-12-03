package net.ofatech.supernaturalbloodlines.core.bloodline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The one feed window Keen Fangs, the Augustine and the Ripper read (panel round 3, #7): five seconds, inclusive at its edge. */
class FeedWindowTest {
    @Test
    void theWindowIsFiveSecondsAndInclusiveAtItsEdge() {
        assertEquals(100, FeedWindow.CHAIN_TICKS);
        assertFalse(FeedWindow.over(400, 400 + FeedWindow.CHAIN_TICKS), "exactly the window after the last bite is still the same feed");
        assertTrue(FeedWindow.over(400, 400 + FeedWindow.CHAIN_TICKS + 1), "one tick over starts a new feed");
    }
}

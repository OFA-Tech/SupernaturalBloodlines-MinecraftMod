package net.ofatech.supernaturalbloodlines.core.bloodline;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class FeedChainTest {
    @Test
    void theExtraIsPaidOncePerFeedNotOncePerBite() {
        FeedChain chain = new FeedChain();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        assertTrue(chain.firstBite(a, b, 0), "the first bite starts a feed");
        for (long t = 10; t <= 400; t += 10) {
            assertFalse(chain.firstBite(a, b, t), "a bite within the window of the last one is the same feed (t=" + t + ")");
        }
        assertTrue(chain.firstBite(a, c, 405), "another victim is a feed of its own");
        assertTrue(chain.firstBite(b, a, 410), "the other way round is another pair");
        assertTrue(chain.firstBite(a, b, 400 + FeedWindow.CHAIN_TICKS + 1), "a pause longer than the window starts a new feed");
    }

    @Test
    void clearForgetsEveryPair() {
        FeedChain chain = new FeedChain();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        chain.firstBite(a, b, 0);
        chain.clear();
        assertTrue(chain.firstBite(a, b, 1), "a cleared chain has no bite on record");
    }
}

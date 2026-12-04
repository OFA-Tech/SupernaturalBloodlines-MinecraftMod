package net.ofatech.supernaturalbloodlines.core.bloodline;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Which bites are the first of their feed, by (biter, victim) pair, inside {@link FeedWindow}. Pure; server thread only. */
public final class FeedChain {
    private final Map<Key, Long> last = new HashMap<>();

    private record Key(UUID biter, UUID victim) {
    }

    /** True when this bite starts a feed: the same pair has not bitten within {@link FeedWindow#CHAIN_TICKS}. Every bite renews the window. */
    public boolean firstBite(UUID biter, UUID victim, long now) {
        last.values().removeIf(t -> FeedWindow.over(t, now));
        Long before = last.put(new Key(biter, victim), now);
        return before == null || FeedWindow.over(before, now);
    }

    public void clear() {
        last.clear();
    }
}

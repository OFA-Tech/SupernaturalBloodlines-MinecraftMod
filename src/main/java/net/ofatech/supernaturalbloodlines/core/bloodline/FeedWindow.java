package net.ofatech.supernaturalbloodlines.core.bloodline;

/** The one feed window: bites of the same biter on the same victim this close together are one feed (Keen Fangs, the Augustine, the Ripper). Pure. */
public final class FeedWindow {
    public static final long CHAIN_TICKS = 5 * 20;

    private FeedWindow() {
    }

    /** True when a bite at {@code now} is past the window of the bite at {@code last}, so it starts a new feed; exactly the window is still the same feed. */
    public static boolean over(long last, long now) {
        return now - last > CHAIN_TICKS;
    }
}

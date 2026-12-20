package net.ofatech.supernaturalbloodlines.core.hud;

/**
 * The client's copy of the server's moon warning ({@link MoonClock.State} and the game ticks to the forced shift). It counts down on its own at the client's
 * game time (20 ticks a second) and takes the server's value only when that is more than {@link #SNAP} off, so the shown time never jumps. Pure.
 */
public final class MoonCountdown {
    /** Two seconds. */
    public static final long SNAP = 40;
    /** The server resends a countdown every second; one not heard of for five seconds is gone (a lost connection, a server without it). */
    public static final long STALE = 100;

    private long ticks = -1;
    private long at;
    private long heardAt;
    private MoonClock.State state = MoonClock.State.NONE;

    public void accept(long serverTicks, MoonClock.State newState, long now) {
        boolean snap = newState != state || serverTicks < 0 || ticks < 0 || now < at || Math.abs(ticks - (now - at) - serverTicks) > SNAP;
        if (snap) {
            ticks = serverTicks;
            at = now;
        }
        state = newState;
        heardAt = now;
    }

    /** The game ticks left, -1 for no countdown. */
    public long left(long now) {
        return ticks < 0 ? -1 : Math.max(0, ticks - (now - at));
    }

    public MoonClock.State state(long now) {
        return ticks >= 0 && now - heardAt > STALE ? MoonClock.State.NONE : state;
    }

    public void reset() {
        ticks = -1;
        at = 0;
        heardAt = 0;
        state = MoonClock.State.NONE;
    }
}

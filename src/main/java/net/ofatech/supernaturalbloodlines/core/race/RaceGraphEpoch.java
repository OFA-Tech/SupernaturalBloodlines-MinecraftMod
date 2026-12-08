package net.ofatech.supernaturalbloodlines.core.race;

import java.util.concurrent.atomic.AtomicLong;

/** Counts the changes of the evolution graph that are not Tensura's own (the race merge's table was rebuilt): whoever caches a walk of it compares this to know. */
public final class RaceGraphEpoch {
    private static final AtomicLong EPOCH = new AtomicLong();

    private RaceGraphEpoch() {
    }

    public static long get() {
        return EPOCH.get();
    }

    public static void bump() {
        EPOCH.incrementAndGet();
    }
}

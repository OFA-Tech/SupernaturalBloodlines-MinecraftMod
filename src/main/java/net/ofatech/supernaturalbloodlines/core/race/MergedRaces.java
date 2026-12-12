package net.ofatech.supernaturalbloodlines.core.race;

import java.util.Map;
import java.util.function.Supplier;

/** What the race merge part tells the parts that read race lines, without naming it: merged race id -> kept race id. Empty with the part off. */
public final class MergedRaces {
    private static volatile Supplier<Map<String, String>> merged = Map::of;

    private MergedRaces() {
    }

    /** The race merge part installs where its table is. */
    public static void install(Supplier<Map<String, String>> supplier) {
        merged = supplier == null ? Map::of : supplier;
    }

    public static Map<String, String> merged() {
        try {
            return merged.get();
        } catch (RuntimeException e) {
            return Map.of();
        }
    }
}

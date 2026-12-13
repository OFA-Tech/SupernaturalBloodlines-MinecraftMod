package net.ofatech.supernaturalbloodlines.core.race;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** What the race merge part tells the parts that read race lines, without naming it: merged race id -> kept race id. Empty with the part off. */
public final class MergedRaces {
    private static volatile Supplier<Map<String, String>> merged = Map::of;
    private static volatile Supplier<List<Set<String>>> groups = List::of;
    private static volatile Supplier<Set<String>> startRemoved = Set::of;

    private MergedRaces() {
    }

    /** The race merge part installs where its table is. */
    public static void install(Supplier<Map<String, String>> supplier) {
        merged = supplier == null ? Map::of : supplier;
    }

    /** The race merge part installs where its groups are (each group's merged and kept races). */
    public static void installGroups(Supplier<List<Set<String>>> supplier) {
        groups = supplier == null ? List::of : supplier;
    }

    /** The race merge part installs where its removed start races are (races in a start pool that are not the first stage of their line). */
    public static void installStartRemoved(Supplier<Set<String>> supplier) {
        startRemoved = supplier == null ? Set::of : supplier;
    }

    public static Set<String> startRemoved() {
        try {
            return startRemoved.get();
        } catch (RuntimeException e) {
            return Set.of();
        }
    }

    public static Map<String, String> merged() {
        try {
            return merged.get();
        } catch (RuntimeException e) {
            return Map.of();
        }
    }

    public static List<Set<String>> groups() {
        try {
            return groups.get();
        } catch (RuntimeException e) {
            return List.of();
        }
    }
}

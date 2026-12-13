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

    private static volatile java.util.function.Predicate<java.util.UUID> redirectWaiting = id -> false;

    /** The race merge part installs how to ask whether a player's kept stage is still waiting to be set (a redirect that failed inside the event is set a tick later). */
    public static void installRedirectWaiting(java.util.function.Predicate<java.util.UUID> test) {
        redirectWaiting = test == null ? id -> false : test;
    }

    /** True while this player's redirect is waiting for the next tick: their race is the half-done one, not yet the kept stage. */
    public static boolean redirectWaiting(java.util.UUID player) {
        try {
            return redirectWaiting.test(player);
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static Set<String> startRemoved() {
        try {
            return startRemoved.get();
        } catch (RuntimeException e) {
            return Set.of();
        }
    }

    /**
     * Whether a race change queued for {@code queued} landed: the player has that race, or exactly the merge data's kept stage of it (the redirect set it in
     * the change's place). Anything else, the old race included, means a listener refused the change. Pure.
     */
    public static boolean landedOn(String queued, String now, Map<String, String> merged) {
        return now != null && (now.equals(queued) || now.equals(merged.get(queued)));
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

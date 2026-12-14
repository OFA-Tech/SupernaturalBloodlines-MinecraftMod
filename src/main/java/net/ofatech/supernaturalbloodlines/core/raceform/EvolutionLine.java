package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** The races a race can grow into on every branch, itself first, and the races merged into any of them. Pure. */
public final class EvolutionLine {
    /** More races than any real tree has; a loop in the data cannot run away. */
    private static final int CAP = 128;

    private EvolutionLine() {
    }

    /** {@code start} and every race reachable from it by {@code next}, in the order met (breadth first); a race whose list throws counts as having none. */
    public static List<String> closure(String start, Function<String, List<String>> next) {
        Set<String> seen = new LinkedHashSet<>();
        ArrayDeque<String> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty() && seen.size() < CAP) {
            List<String> following;
            try {
                following = next.apply(queue.poll());
            } catch (RuntimeException e) {
                following = List.of();
            }
            for (String id : following == null ? List.<String>of() : following) {
                if (id != null && !id.isEmpty() && seen.size() < CAP && seen.add(id)) {
                    queue.add(id);
                }
            }
        }
        return List.copyOf(seen);
    }

    /** The whole tree of a race: {@link #closure} and, after it, every race that the merge table folds into it or into a race above it (merged id -> kept id). */
    public static List<String> tree(String start, Function<String, List<String>> next, Map<String, String> merged) {
        return tree(start, next, merged, List.of());
    }

    /**
     * As {@link #tree(String, Function, Map)}, then every race of each merged line ({@link #mergedLines}) the race is at or below. A merge's pieces go down its line only
     * (owner 2026-12-14): a race above a merge group, or beside it, is not offered the races merged into it (a plain Human, not the ghoul's veins and eyes).
     */
    public static List<String> tree(String start, Function<String, List<String>> next, Map<String, String> merged, List<Line> lines) {
        Set<String> out = new LinkedHashSet<>(closure(start, next));
        merged.forEach((from, kept) -> {
            if (kept.equals(start) || closure(kept, next).contains(start)) {
                out.add(from);
            }
        });
        for (Line line : lines) {
            if (line.below().contains(start)) {
                out.addAll(line.all());
            }
        }
        return List.copyOf(out);
    }

    /** A merged line: the races at or below its merge group (the group and every branch below it), and the whole line (those and the path above, to a first stage). */
    public record Line(Set<String> below, Set<String> all) {
    }

    /**
     * The merged lines (owner rule 2026-12-13): for each merge group (its merged and kept races, as one node), every race on the path above any of them up to a first
     * stage (a race {@code firstStage} accepts, or one nothing evolves into), and every race on every branch below any of them. Never an ancestor's other branches, so
     * lines that only share an ancestor stay apart. Every race at or below the group shares the whole line ({@link #tree}). {@code all} are every race {@code next} knows.
     */
    public static List<Line> mergedLines(Collection<String> all, Function<String, List<String>> next, Collection<? extends Collection<String>> groups,
            java.util.function.Predicate<String> firstStage) {
        Map<String, Set<String>> parents = new java.util.HashMap<>();
        for (String race : all) {
            List<String> following;
            try {
                following = next.apply(race);
            } catch (RuntimeException e) {
                following = List.of();
            }
            for (String child : following == null ? List.<String>of() : following) {
                parents.computeIfAbsent(child, k -> new LinkedHashSet<>()).add(race);
            }
        }
        List<Line> out = new java.util.ArrayList<>();
        for (Collection<String> group : groups) {
            Set<String> below = new LinkedHashSet<>(closure(group, next));
            Set<String> line = new LinkedHashSet<>(below);
            line.addAll(closure(group, r -> firstStage.test(r) ? List.of() : List.copyOf(parents.getOrDefault(r, Set.of()))));
            out.add(new Line(Set.copyOf(below), Set.copyOf(line)));
        }
        return out;
    }

    private static List<String> closure(Collection<String> starts, Function<String, List<String>> next) {
        Set<String> out = new LinkedHashSet<>();
        starts.forEach(s -> out.addAll(closure(s, next)));
        return List.copyOf(out);
    }
}

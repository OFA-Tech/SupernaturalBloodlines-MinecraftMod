package net.ofatech.supernaturalbloodlines.core.raceform;

import java.util.ArrayDeque;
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

    /** The whole tree of a race: {@link #closure} and, after it, every race that the merge table folds into one of those (merged id -> kept id). */
    public static List<String> tree(String start, Function<String, List<String>> next, Map<String, String> merged) {
        Set<String> out = new LinkedHashSet<>(closure(start, next));
        merged.forEach((from, kept) -> {
            if (out.contains(kept)) {
                out.add(from);
            }
        });
        return List.copyOf(out);
    }
}

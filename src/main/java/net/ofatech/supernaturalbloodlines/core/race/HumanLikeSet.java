package net.ofatech.supernaturalbloodlines.core.race;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The human-like races (R360): Tensura's tag plus the closure of its evolutions, minus the races {@code excluded} says (undead, daemon, the vampire
 * line), plus ours, then the config's edits, then the world's. The closure never enters an excluded race and never walks through one. Pure.
 */
public final class HumanLikeSet {
    public enum Source { TENSURA_TAG, EVOLUTION, FALLBACK, OURS, CONFIG_ADDED, WORLD_ADDED, EVOLUTION_SEED, REACHES }

    /**
     * {@code dynamic} off, or an empty tag, answers {@code fallback} as the base. {@code nextEvolutions} may throw: that race's branch is skipped
     * and recorded in {@link Result#skipped()}.
     */
    public record Inputs(boolean dynamic, Set<String> tag, Function<String, List<String>> nextEvolutions, Predicate<String> excluded,
                         Set<String> fallback, Set<String> ours, Set<String> configAdd, Set<String> configRemove, Set<String> worldAdd,
                         Set<String> worldRemove) {
    }

    public record Result(Set<String> ids, Map<String, Source> why, List<String> skipped) {
    }

    private HumanLikeSet() {
    }

    /**
     * The set the bloodline and biology checks use by default (R361): {@code strict} plus the {@code seeds} (humanoid races of lines Tensura's tag leaves out; only those listed, never what they evolve into)
     * plus every race that reaches one of those, or one of {@code strict}, along {@code line} (the real evolution graph: next, default,
     * awakening and harvest-festival evolutions). The walk is iterative and keeps a seen set, so a cycle or a long line ends. An excluded race is never added and
     * is a dead end; a race edited out of the set (last edit a removal) is not added though it reaches one, but its line is still walked through; an edit in
     * {@code strict} is never undone. A race whose {@code line} throws is skipped and recorded. Pure.
     */
    public static Result byEvolution(Result strict, Inputs in, Collection<String> allRaces, Set<String> seeds, Function<String, List<String>> line) {
        Map<String, Source> why = new LinkedHashMap<>(strict.why());
        Set<String> skipped = new LinkedHashSet<>(strict.skipped());
        Map<String, List<String>> edges = new HashMap<>();
        Function<String, List<String>> next = id -> edges.computeIfAbsent(id, k -> {
            try {
                return line.apply(k);
            } catch (RuntimeException e) {
                skipped.add(k);
                return List.of();
            }
        });
        Set<String> known = new HashSet<>(allRaces);
        Deque<String> todo = new ArrayDeque<>();
        for (String seed : new TreeSet<>(seeds)) {
            if (known.contains(seed) && !in.excluded().test(seed) && !removedByEdits(in, seed)) {
                why.putIfAbsent(seed, Source.EVOLUTION_SEED);
            }
        }
        Map<String, Set<String>> before = new HashMap<>();
        for (String id : new TreeSet<>(known)) {
            if (in.excluded().test(id)) {
                continue;
            }
            for (String n : next.apply(id)) {
                before.computeIfAbsent(n, k -> new TreeSet<>()).add(id);
            }
        }
        Set<String> seen = new HashSet<>(why.keySet());
        todo.addAll(new TreeSet<>(why.keySet()));
        while (!todo.isEmpty()) {
            for (String p : before.getOrDefault(todo.poll(), Set.of())) {
                if (seen.add(p)) {
                    todo.add(p);
                    if (!removedByEdits(in, p)) {
                        why.putIfAbsent(p, Source.REACHES);
                    }
                }
            }
        }
        return new Result(Set.copyOf(why.keySet()), Map.copyOf(why), List.copyOf(skipped));
    }

    /** True when the last of the config's and the world's edits to this race is a removal (the order {@link #compute} applies them in). */
    private static boolean removedByEdits(Inputs in, String id) {
        if (in.worldAdd().contains(id)) {
            return false;
        }
        if (in.worldRemove().contains(id)) {
            return true;
        }
        return !in.configAdd().contains(id) && in.configRemove().contains(id);
    }

    public static Result compute(Inputs in) {
        Map<String, Source> why = new LinkedHashMap<>();
        List<String> skipped = new ArrayList<>();
        if (in.dynamic() && !in.tag().isEmpty()) {
            Deque<String> todo = new ArrayDeque<>();
            for (String id : new TreeSet<>(in.tag())) {
                if (!in.excluded().test(id) && why.putIfAbsent(id, Source.TENSURA_TAG) == null) {
                    todo.add(id);
                }
            }
            while (!todo.isEmpty()) {
                String id = todo.poll();
                List<String> next;
                try {
                    next = in.nextEvolutions().apply(id);
                } catch (RuntimeException e) {
                    skipped.add(id);
                    continue;
                }
                for (String n : next) {
                    if (!in.excluded().test(n) && why.putIfAbsent(n, Source.EVOLUTION) == null) {
                        todo.add(n);
                    }
                }
            }
        } else {
            in.fallback().forEach(id -> why.put(id, Source.FALLBACK));
        }
        in.ours().forEach(id -> why.putIfAbsent(id, Source.OURS));
        in.configRemove().forEach(why::remove);
        in.configAdd().forEach(id -> why.put(id, Source.CONFIG_ADDED));
        in.worldRemove().forEach(why::remove);
        in.worldAdd().forEach(id -> why.put(id, Source.WORLD_ADDED));
        return new Result(Set.copyOf(why.keySet()), Map.copyOf(why), List.copyOf(skipped));
    }
}

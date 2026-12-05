package net.ofatech.supernaturalbloodlines.core.race;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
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
    public enum Source { TENSURA_TAG, EVOLUTION, FALLBACK, OURS, CONFIG_ADDED, WORLD_ADDED }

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

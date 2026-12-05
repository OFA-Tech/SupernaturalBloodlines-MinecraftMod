package net.ofatech.supernaturalbloodlines.core.copied;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A player's private record: the game time each ability kind is ready again, the (creature type, route) pairs already rolled for a skill copy, and how many
 * skills were copied. Everything is bounded, so a long game cannot grow the save without limit.
 */
public record CopiedState(Map<String, Long> readyAt, Set<String> tried, int copied) {
    public static final CopiedState NONE = new CopiedState(Map.of(), Set.of(), 0);
    public static final int MAX_TRIED = 2048;

    public static final Codec<CopiedState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, Codec.LONG).lenientOptionalFieldOf("ready", Map.<String, Long>of()).forGetter(CopiedState::readyAt),
            Codec.STRING.listOf().lenientOptionalFieldOf("tried", List.of()).forGetter(s -> s.tried().stream().sorted().toList()),
            Codec.INT.lenientOptionalFieldOf("copied", 0).forGetter(CopiedState::copied)).apply(i, (r, t, c) -> new CopiedState(r, Set.copyOf(t), c)));

    public CopiedState {
        readyAt = Map.copyOf(readyAt);
        tried = Set.copyOf(tried);
    }

    public boolean ready(String kind, long now) {
        return now >= readyAt.getOrDefault(kind, 0L);
    }

    public CopiedState withReady(String kind, long at) {
        Map<String, Long> next = new HashMap<>(readyAt);
        next.put(kind, at);
        return new CopiedState(next, tried, copied);
    }

    public CopiedState withTried(String key, int cap) {
        if (tried.contains(key) || tried.size() >= cap) {
            return this;
        }
        Set<String> next = new HashSet<>(tried);
        next.add(key);
        return new CopiedState(readyAt, next, copied);
    }

    public CopiedState withCopied() {
        return new CopiedState(readyAt, tried, copied + 1);
    }
}

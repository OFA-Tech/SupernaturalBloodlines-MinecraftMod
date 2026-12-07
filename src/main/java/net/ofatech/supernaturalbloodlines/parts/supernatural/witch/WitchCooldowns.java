package net.ofatech.supernaturalbloodlines.parts.supernatural.witch;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;

/** Recovery of the spells, by player and spell, in game time. Kept in memory: a restart gives every spell back. */
public final class WitchCooldowns {
    private static final Map<UUID, Map<String, Long>> READY_AT = new ConcurrentHashMap<>();

    private WitchCooldowns() {
    }

    public static int left(ServerPlayer p, String key) {
        Long at = READY_AT.getOrDefault(p.getUUID(), Map.of()).get(key);
        long left = at == null ? 0L : at - p.level().getGameTime();
        return (int) Math.max(0L, Math.min(left, Integer.MAX_VALUE));
    }

    public static boolean ready(ServerPlayer p, String key) {
        return left(p, key) == 0;
    }

    public static void start(ServerPlayer p, String key, int ticks) {
        READY_AT.computeIfAbsent(p.getUUID(), k -> new ConcurrentHashMap<>()).put(key, p.level().getGameTime() + ticks);
    }

    public static void clear(ServerPlayer p) {
        READY_AT.remove(p.getUUID());
    }
}

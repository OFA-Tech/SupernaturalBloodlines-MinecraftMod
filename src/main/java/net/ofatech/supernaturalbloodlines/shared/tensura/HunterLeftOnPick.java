package net.ofatech.supernaturalbloodlines.shared.tensura;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The rule that an undead or daemon race takes a hunter out of the hunters runs in the same SET_RACE event as the race mapping and may run first. This
 * remembers, for that one game tick, that the player was a hunter when the race was set, so the mapping still leaves a hunter's pick alone (R348).
 * Server thread only. Pure.
 */
public final class HunterLeftOnPick {
    private static final Map<UUID, Long> LEFT = new HashMap<>();

    private HunterLeftOnPick() {
    }

    public static void mark(UUID player, long gameTime) {
        LEFT.put(player, gameTime);
    }

    /** True when the player left the hunters in this same tick; the mark is used up. */
    public static boolean consume(UUID player, long gameTime) {
        Long at = LEFT.remove(player);
        return at != null && at == gameTime;
    }
}

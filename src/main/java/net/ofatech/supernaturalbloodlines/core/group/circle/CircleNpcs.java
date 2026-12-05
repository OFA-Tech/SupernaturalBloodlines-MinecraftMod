package net.ofatech.supernaturalbloodlines.core.group.circle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Which coven subordinates stand in a circle and add to its size: each owner's nearest ones, up to the cap, and only in a circle of at least two players
 * (a lone witch with her subordinate is not a circle). They never pay and are never counted as payers.
 */
public final class CircleNpcs {
    private CircleNpcs() {
    }

    /** A subordinate near the chalk and the player it belongs to. */
    public record Owned(UUID owner, UUID npc, double distSq) {
    }

    public static List<UUID> pick(int playersInPlan, int capPerOwner, List<Owned> candidates) {
        if (playersInPlan < 2 || capPerOwner <= 0) {
            return List.of();
        }
        Map<UUID, List<Owned>> byOwner = new HashMap<>();
        for (Owned o : candidates) {
            byOwner.computeIfAbsent(o.owner(), k -> new ArrayList<>()).add(o);
        }
        List<UUID> out = new ArrayList<>();
        for (List<Owned> list : byOwner.values()) {
            list.stream().sorted(Comparator.comparingDouble(Owned::distSq).thenComparing(Owned::npc)).limit(capPerOwner).forEach(o -> out.add(o.npc()));
        }
        return List.copyOf(out);
    }

    public static int count(int playersInPlan, int capPerOwner, List<Owned> candidates) {
        return pick(playersInPlan, capPerOwner, candidates).size();
    }
}
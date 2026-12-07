package net.ofatech.supernaturalbloodlines.shared.compat;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Leaves out of Xaero's tracked-player list (the party and team members a server syncs to a map, drawn as a head at their exact spot) whoever the world does not
 * show. Both the Minimap's and the World Map's manager keep a private map {@code trackedPlayers} keyed by player id, and draw from it every frame. The radar prune
 * (R641) would otherwise push a hidden party member from the radar onto this list. Vanilla and java types only.
 */
public final class TrackerPrune {
    private TrackerPrune() {
    }

    /** Removes every entry whose id {@code hide} says; the count removed. A map that cannot be changed throws {@link UnsupportedOperationException}. */
    public static int prune(Map<?, ?> tracked, Predicate<UUID> hide) {
        int before = tracked.size();
        tracked.keySet().removeIf(key -> key instanceof UUID id && hide.test(id));
        return before - tracked.size();
    }

    /** The manager's {@code trackedPlayers} map, found by name from its class up. */
    public static Map<?, ?> trackedPlayers(Object manager) throws ReflectiveOperationException {
        for (Class<?> type = manager.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField("trackedPlayers");
                field.setAccessible(true);
                if (field.get(manager) instanceof Map<?, ?> map) {
                    return map;
                }
            } catch (NoSuchFieldException ignored) {
                // keep looking in the base class
            }
        }
        throw new NoSuchFieldException("trackedPlayers in " + manager.getClass().getName());
    }
}

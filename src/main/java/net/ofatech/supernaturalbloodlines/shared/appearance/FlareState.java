package net.ofatech.supernaturalbloodlines.shared.appearance;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Which players' eyes flare now, by entity id, as the server last said ({@link FlareService}). Kept on the client only; plain Java so the payload handler is safe anywhere. */
public final class FlareState {
    private static final Set<Integer> ON = ConcurrentHashMap.newKeySet();

    private FlareState() {
    }

    public static void set(int entityId, boolean on) {
        if (on) {
            ON.add(entityId);
        } else {
            ON.remove(entityId);
        }
    }

    public static boolean on(int entityId) {
        return ON.contains(entityId);
    }

    public static void clear() {
        ON.clear();
    }
}

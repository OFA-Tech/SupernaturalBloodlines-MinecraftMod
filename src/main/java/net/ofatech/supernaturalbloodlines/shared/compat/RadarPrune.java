package net.ofatech.supernaturalbloodlines.shared.compat;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Leaves out of a minimap radar what the world does not show. Xaero's Minimap (All Rights Reserved: reached by method name, never linked) fills its radar lists once
 * per client tick and draws them every frame from the same lists, so removing an entity from them after the tick's update takes it off the radar and the world map's
 * radar until the next tick. Vanilla and java types only.
 */
public final class RadarPrune {
    private RadarPrune() {
    }

    /** Removes from every list what {@code hide} says; the count removed. A list that cannot be changed throws {@link UnsupportedOperationException}: the caller must not go on as if it had worked. */
    public static int prune(Iterable<? extends Iterable<?>> lists, Predicate<Object> hide) {
        int removed = 0;
        for (Iterable<?> list : lists) {
            Iterator<?> it = list.iterator();
            while (it.hasNext()) {
                if (hide.test(it.next())) {
                    it.remove();
                    removed++;
                }
            }
        }
        return removed;
    }

    /**
     * The entity lists of the radar of a Xaero minimap module ({@code BuiltInHudModules.MINIMAP}): {@code getCurrentSession().getRadarSession().getState().getRadarLists()},
     * each list's {@code getEntities()}. Empty while there is no session.
     */
    public static List<Iterable<?>> entityLists(Object minimapModule) throws ReflectiveOperationException {
        List<Iterable<?>> out = new ArrayList<>();
        Object session = call(minimapModule, "getCurrentSession");
        if (session == null) {
            return out;
        }
        Object radar = call(session, "getRadarSession");
        Object state = radar == null ? null : call(radar, "getState");
        Object lists = state == null ? null : call(state, "getRadarLists");
        if (!(lists instanceof Iterable<?> each)) {
            return out;
        }
        for (Object list : each) {
            if (call(list, "getEntities") instanceof Iterable<?> entities) {
                out.add(entities);
            }
        }
        return out;
    }

    private static Object call(Object target, String method) throws ReflectiveOperationException {
        try {
            return target.getClass().getMethod(method).invoke(target);
        } catch (InvocationTargetException e) {
            throw new ReflectiveOperationException(e.getCause());
        }
    }
}

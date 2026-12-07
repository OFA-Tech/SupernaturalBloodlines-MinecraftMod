package net.ofatech.supernaturalbloodlines.shared.compat;

import java.lang.reflect.InvocationTargetException;

/** Reaches into a Xaero object by method name (All Rights Reserved: never linked). Vanilla and java types only. */
public final class XaeroReach {
    private XaeroReach() {
    }

    /** Calls each no-argument public method in turn; null as soon as a link is null. A renamed method is a {@link NoSuchMethodException}, never a quiet null. */
    public static Object follow(Object start, String... methods) throws ReflectiveOperationException {
        Object at = start;
        for (String method : methods) {
            if (at == null) {
                return null;
            }
            try {
                at = at.getClass().getMethod(method).invoke(at);
            } catch (InvocationTargetException e) {
                throw new ReflectiveOperationException(e.getCause());
            }
        }
        return at;
    }
}

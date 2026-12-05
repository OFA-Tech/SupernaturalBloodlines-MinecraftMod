package net.ofatech.supernaturalbloodlines.core.spirit;

import java.util.EnumSet;
import java.util.Set;

/** Which contracts a player holds, one bit per {@link Spirit} in its order (the hub grid's payload). Pure. */
public final class ContractMask {
    public static final int FULL = (1 << Spirit.values().length) - 1;

    private ContractMask() {
    }

    public static int of(Set<Spirit> held) {
        int mask = 0;
        for (Spirit s : held) {
            mask |= 1 << s.ordinal();
        }
        return mask;
    }

    public static boolean has(int mask, Spirit s) {
        return (mask & (1 << s.ordinal())) != 0;
    }

    public static boolean complete(int mask) {
        return (mask & FULL) == FULL;
    }

    public static Set<Spirit> spirits(int mask) {
        Set<Spirit> out = EnumSet.noneOf(Spirit.class);
        for (Spirit s : Spirit.values()) {
            if (has(mask, s)) {
                out.add(s);
            }
        }
        return out;
    }
}

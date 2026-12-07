package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.Map;
import java.util.StringJoiner;
import java.util.function.Function;

/** The credits line of the header: "Vampire 3 · Werewolf 5 · Supernatural 2", in kind order, zero kept. Pure. */
public final class Credits {
    private Credits() {
    }

    public static String line(Map<PointKind, Integer> credits, Function<PointKind, String> label) {
        StringJoiner j = new StringJoiner(" · ");
        for (PointKind k : PointKind.values()) {
            Integer n = credits.get(k);
            if (n != null) {
                j.add(label.apply(k) + " " + n);
            }
        }
        return j.toString();
    }
}

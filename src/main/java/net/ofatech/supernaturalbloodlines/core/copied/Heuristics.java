package net.ofatech.supernaturalbloodlines.core.copied;

import java.util.ArrayList;
import java.util.List;

/** The traits a creature type with no table entry gets from facts its type already states. No ability comes from a guess. */
public final class Heuristics {
    private Heuristics() {
    }

    public static List<String> traits(boolean fireImmune, boolean aquatic, boolean fallImmune) {
        List<String> out = new ArrayList<>();
        if (fireImmune) {
            out.add("fire_immune");
        }
        if (aquatic) {
            out.add("water_breathing");
            out.add("swimmer");
        }
        if (fallImmune) {
            out.add("no_fall");
        }
        return List.copyOf(out);
    }
}

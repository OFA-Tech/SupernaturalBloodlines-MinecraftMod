package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Either-or skills (a node holding two skills, of which one may be taken) are two discs joined by a small "or" mark between them, not a diamond (R532). Pure. */
public final class Forks {
    /** The two (or more) nodes of one either-or group and the place of the mark: the middle of the group. */
    public record Fork(List<String> ids, double x, double y) {
    }

    private Forks() {
    }

    public static List<Fork> of(List<MapNode> nodes, SkillMapGraph graph) {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (MapNode n : nodes) {
            if (n.exclusive() != null) {
                groups.computeIfAbsent(n.exclusive(), k -> new ArrayList<>()).add(n.id());
            }
        }
        List<Fork> out = new ArrayList<>();
        for (List<String> ids : groups.values()) {
            if (ids.size() < 2) {
                continue;
            }
            double sx = 0, sy = 0;
            for (String id : ids) {
                Point p = graph.position(id);
                sx += p.x();
                sy += p.y();
            }
            out.add(new Fork(List.copyOf(ids), sx / ids.size(), sy / ids.size()));
        }
        return out;
    }
}

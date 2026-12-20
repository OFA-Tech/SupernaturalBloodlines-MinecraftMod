package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * The Guide's collapsible groups: a group is open while its {@code section/group} key is in the stored list (the hub client config), so every group starts
 * closed and one the player opens stays open. Pure.
 */
public final class GuideFolds {
    /** The most keys kept: far over any pack's groups (one per mod with creatures or books), so a hand-edited file cannot grow without end. */
    public static final int MAX = 512;

    private GuideFolds() {
    }

    public static String key(String section, String group) {
        return section + "/" + group;
    }

    public static boolean open(Collection<String> stored, String section, String group) {
        return stored.contains(key(section, group));
    }

    /** {@code stored} with the group flipped: added (newest last) when closed, removed when open. The oldest keys go past {@link #MAX}. */
    public static List<String> toggle(List<String> stored, String section, String group) {
        String k = key(section, group);
        List<String> out = new ArrayList<>(stored);
        if (!out.remove(k)) {
            out.add(k);
        }
        return List.copyOf(out.subList(Math.max(0, out.size() - MAX), out.size()));
    }
}

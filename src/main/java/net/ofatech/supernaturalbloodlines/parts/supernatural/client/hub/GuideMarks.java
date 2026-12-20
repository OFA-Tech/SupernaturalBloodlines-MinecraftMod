package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** The Guide codex's bookmarks: entry ids in the order added, at most {@link #MAX} (B8). Pure; stored by {@link HubClientConfig}. */
public final class GuideMarks {
    public static final int MAX = 32;

    private GuideMarks() {
    }

    /** A new list: {@code id} removed if there, else added at the end unless the list is full. */
    public static List<String> toggle(List<String> marks, String id) {
        List<String> out = new ArrayList<>(marks);
        if (!out.removeIf(id::equals) && !full(marks)) {
            out.add(id);
        }
        return List.copyOf(out);
    }

    /**
     * {@code marks}, and when full without the oldest ids {@code shown} rejects, just enough of them to free one slot: a bookmark of a mod or race not here
     * cannot be removed here, so the oldest gives up its slot.
     */
    public static List<String> makeRoom(List<String> marks, Predicate<String> shown) {
        List<String> out = new ArrayList<>(marks);
        for (int i = 0; full(out) && i < out.size(); ) {
            if (shown.test(out.get(i))) {
                i++;
            } else {
                out.remove(i);
            }
        }
        return full(out) ? marks : List.copyOf(out); // nothing hidden enough to free a slot: unchanged, and the star says the list is full
    }

    public static boolean full(List<String> marks) {
        return marks.size() >= MAX;
    }
}

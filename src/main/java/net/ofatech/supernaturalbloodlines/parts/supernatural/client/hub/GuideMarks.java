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

    /** {@code marks}, and when full without the ids {@code shown} rejects: a bookmark of a mod or race not here cannot be removed here, so it gives up its slot. */
    public static List<String> makeRoom(List<String> marks, Predicate<String> shown) {
        return full(marks) ? marks.stream().filter(shown).toList() : marks;
    }

    public static boolean full(List<String> marks) {
        return marks.size() >= MAX;
    }
}

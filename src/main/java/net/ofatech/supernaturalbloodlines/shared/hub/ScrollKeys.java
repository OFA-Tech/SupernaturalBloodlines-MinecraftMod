package net.ofatech.supernaturalbloodlines.shared.hub;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** What each scrolling region shows (a chapter, a book, a task): a region that starts showing something else starts at its top. Pure. */
public final class ScrollKeys {
    private final Map<String, Object> shown = new HashMap<>();

    /** Records that {@code region} shows {@code key}; true when it showed something else before, so its scroll goes back to the top. */
    public boolean opened(String region, Object key) {
        boolean had = shown.containsKey(region);
        Object old = shown.put(region, key);
        return had && !Objects.equals(old, key);
    }

    public void clear() {
        shown.clear();
    }
}

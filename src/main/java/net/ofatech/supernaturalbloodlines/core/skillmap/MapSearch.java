package net.ofatech.supernaturalbloodlines.core.skillmap;

import java.util.Locale;

/** The map's search: a blank query matches everything, else any text containing it, ignoring case. */
public final class MapSearch {
    private MapSearch() {
    }

    public static boolean matches(String query, String... texts) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String q = query.strip().toLowerCase(Locale.ROOT);
        for (String t : texts) {
            if (t != null && t.toLowerCase(Locale.ROOT).contains(q)) {
                return true;
            }
        }
        return false;
    }
}

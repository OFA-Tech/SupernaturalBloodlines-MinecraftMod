package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Where the player is in the Guide codex, the Back stack and the search query (design doc §6). Static so every theme page shares one place, which
 * survives a theme switch and reopening the hub; {@link #reset()} on logout. Pure.
 */
public final class GuideNav {
    /** @param section null on the landing page; @param entry null on a section page */
    public record Location(String section, String entry) {
        public static final Location LANDING = new Location(null, null);
    }

    static final int DEPTH = 16;
    private static final Deque<Location> STACK = new ArrayDeque<>();
    private static Location at = Location.LANDING;
    private static String query = "";
    /** Whether the landing page's search field has the keyboard; cleared on logout, when the hub leaves the Guide and when it closes. */
    private static boolean typing;

    private GuideNav() {
    }

    public static Location at() {
        return at;
    }

    public static void openSection(String section) {
        go(new Location(section, null));
    }

    public static void openEntry(String section, String entry) {
        go(new Location(section, entry));
    }

    /** From search, Continue reading or a bookmark: Back returns to the landing page wherever the player was. */
    public static void openFromLanding(String section, String entry) {
        at = Location.LANDING;
        go(new Location(section, entry));
    }

    /** Previous or Next inside the section: replaces, so Back still goes up one level. */
    public static void step(String entry) {
        at = new Location(at.section(), entry);
    }

    /** False when there is nothing to go back to. */
    public static boolean back() {
        if (STACK.isEmpty()) {
            return false;
        }
        at = STACK.pop();
        return true;
    }

    /** A breadcrumb or the Back button: pops until {@code to}; when the stack runs out first (an entry opened from search), goes there anyway. */
    public static void up(Location to) {
        while (!at.equals(to) && back()) {
            // popped one level
        }
        at = to;
    }

    public static void reset() {
        STACK.clear();
        at = Location.LANDING;
        query = "";
        typing = false;
    }

    /** The hub closed by any way (Esc, death, kick, another screen): the next hub must not open with the search field holding the keys. */
    public static void hubClosed() {
        typing = false;
    }

    public static boolean typing() {
        return typing;
    }

    public static void typing(boolean on) {
        typing = on;
    }

    public static String query() {
        return query;
    }

    public static void query(String q) {
        query = q == null ? "" : q;
    }

    /** The open Diaries book's entry id, or null. */
    public static String book() {
        return at.entry() != null && at.entry().startsWith("book:") ? at.entry() : null;
    }

    /** Back to the landing page, with an empty stack, when the current section or entry is no longer shown (race change, part off, mod gone). */
    public static void keepIn(List<String> visibleIds, Set<String> visibleSections) {
        boolean gone = at.section() != null && (!visibleSections.contains(at.section()) || at.entry() != null && !visibleIds.contains(at.entry()));
        if (gone) {
            STACK.clear();
            at = Location.LANDING;
        }
    }

    /** The {@code f.shows} key: a new location or query opens the page at the top. */
    public static String key() {
        return (at.section() == null ? "" : at.section()) + "|" + (at.entry() == null ? "" : at.entry()) + "|" + query;
    }

    /** The id {@code dir} steps from {@code id} in {@code ids}; empty past either end (no wrap) or when {@code id} is not there. */
    public static Optional<String> neighbour(List<String> ids, String id, int dir) {
        int i = ids.indexOf(id);
        int j = i + dir;
        return i < 0 || j < 0 || j >= ids.size() ? Optional.empty() : Optional.of(ids.get(j));
    }

    private static void go(Location to) {
        STACK.push(at);
        if (STACK.size() > DEPTH) {
            STACK.removeLast();
        }
        at = to;
    }
}

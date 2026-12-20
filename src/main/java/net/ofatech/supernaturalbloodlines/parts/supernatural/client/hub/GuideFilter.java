package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import java.util.Collection;
import java.util.List;

/**
 * The Bestiary's and the Lore's list filters (found / unknown, one mod, bosses / creatures), their sort and the page shown. They change only the list drawn:
 * every counter still counts the whole section. Pure; the state is kept for the session.
 */
public final class GuideFilter {
    public enum Found { ALL, FOUND, UNKNOWN }

    public enum Kind { ALL, BOSSES, CREATURES }

    public enum Sort { MOD, AZ }

    /** Lines (group headings and entries) on one page of the list. */
    public static final int PAGE = 60;

    /** @param mod the one group (a mod) kept, or null for all */
    public record State(Found found, String mod, Kind kind, Sort sort, int page) {
        public static final State ALL = new State(Found.ALL, null, Kind.ALL, Sort.MOD, 0);

        public State found(Found f) {
            return new State(f, mod, kind, sort, 0);
        }

        public State mod(String m) {
            return new State(found, m, kind, sort, 0);
        }

        public State kind(Kind k) {
            return new State(found, mod, k, sort, 0);
        }

        public State sort(Sort s) {
            return new State(found, mod, kind, s, 0);
        }

        public State page(int p) {
            return new State(found, mod, kind, sort, p);
        }

        /** What the list region's scroll follows: another filter starts the list at its top, a fold does not. */
        public String key() {
            return found + "|" + mod + "|" + kind + "|" + sort + "|" + page;
        }
    }

    private GuideFilter() {
    }

    /** Whether an entry of {@code group}, found or not, a boss or not, passes. */
    public static boolean keep(State s, String group, boolean found, boolean boss) {
        return (s.found() == Found.ALL || found == (s.found() == Found.FOUND))
                && (s.mod() == null || s.mod().equals(group))
                && (s.kind() == Kind.ALL || boss == (s.kind() == Kind.BOSSES));
    }

    /** The mod picker's choices: the groups that have entries, in their first-seen order. */
    public static List<String> mods(Collection<String> groups) {
        return groups.stream().distinct().toList();
    }

    public static int pages(int lines) {
        return Math.max(1, (lines + PAGE - 1) / PAGE);
    }

    /** The page {@code page} clamped into the list. */
    public static int clamp(int page, int lines) {
        return Math.max(0, Math.min(page, pages(lines) - 1));
    }

    /** The lines of page {@code page} (clamped). */
    public static <T> List<T> page(List<T> lines, int page) {
        int p = clamp(page, lines.size());
        return lines.subList(p * PAGE, Math.min(lines.size(), (p + 1) * PAGE));
    }
}

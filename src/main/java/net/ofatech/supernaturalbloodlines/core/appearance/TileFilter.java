package net.ofatech.supernaturalbloodlines.core.appearance;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The gallery's filters over the tiles of a slot: a search over the tiles' shown names and toggleable chips. Several chips combine with AND; no chip and no text shows
 * every tile. Pure: the gallery works out each tile's name and flags and draws only what this keeps.
 */
public final class TileFilter {
    /** The chips, in the order they are shown. */
    public enum Chip {
        /** The race tree's own pieces (and the race's own look). */
        RACE,
        /** What the player's kind has: Vampirism's eye styles and fangs. */
        STYLE,
        /** A show character's options (and the starred canon look). */
        STARRED,
        /** What the player wears or has picked now. */
        WORN,
        /** Pieces drawn with a glow layer. */
        GLOWS;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** One tile: the name it shows and the chips it answers to. */
    public record Entry(String name, Set<Chip> flags) {
    }

    /** What a slot's filter holds: the typed text and the chips that are on. */
    public record State(String query, Set<Chip> chips) {
        public static final State EMPTY = new State("", Set.of());

        public State {
            query = query == null ? "" : query;
            chips = chips.isEmpty() ? Set.of() : Set.copyOf(chips);
        }

        public State withQuery(String q) {
            return new State(q, chips);
        }

        public State toggle(Chip chip) {
            EnumSet<Chip> next = chips.isEmpty() ? EnumSet.noneOf(Chip.class) : EnumSet.copyOf(chips);
            if (!next.remove(chip)) {
                next.add(chip);
            }
            return new State(query, next);
        }

        /** Nothing typed (spaces count as nothing) and no chip on: every tile shows. */
        public boolean isEmpty() {
            return query.isBlank() && chips.isEmpty();
        }
    }

    private TileFilter() {
    }

    public static Set<Chip> flags(boolean race, boolean style, boolean starred, boolean worn, boolean glows) {
        EnumSet<Chip> out = EnumSet.noneOf(Chip.class);
        if (race) {
            out.add(Chip.RACE);
        }
        if (style) {
            out.add(Chip.STYLE);
        }
        if (starred) {
            out.add(Chip.STARRED);
        }
        if (worn) {
            out.add(Chip.WORN);
        }
        if (glows) {
            out.add(Chip.GLOWS);
        }
        return out;
    }

    /** The name holds the typed text, ignoring case and the spaces round it, and the tile has every chip that is on. */
    public static boolean matches(Entry e, State s) {
        String q = s.query().strip().toLowerCase(Locale.ROOT);
        return (q.isEmpty() || e.name().toLowerCase(Locale.ROOT).contains(q)) && e.flags().containsAll(s.chips());
    }

    /** The indexes of the tiles the filter keeps, in their order. */
    public static List<Integer> kept(List<Entry> entries, State s) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            if (matches(entries.get(i), s)) {
                out.add(i);
            }
        }
        return out;
    }

    /** The chips to show: those some tile of the slot answers to, and any that is on (so it can be turned off), in {@link Chip} order. */
    public static List<Chip> shown(Collection<Entry> entries, State s) {
        EnumSet<Chip> out = EnumSet.noneOf(Chip.class);
        entries.forEach(e -> out.addAll(e.flags()));
        out.addAll(s.chips());
        return List.copyOf(out);
    }

    /** Nothing is kept although the slot has tiles: the gallery says so and offers to clear the filters. */
    public static boolean emptyState(List<Entry> entries, State s) {
        return !entries.isEmpty() && kept(entries, s).isEmpty();
    }
}
